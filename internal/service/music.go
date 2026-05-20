package service

import (
	"fmt"
	"io"
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"time"

	"music-server/internal/config"
	"music-server/internal/database"
	"music-server/internal/model"

	"github.com/bogem/id3v2"
)

type MusicService struct {
	db  *database.DB
	cfg *config.Config
}

func NewMusicService(db *database.DB, cfg *config.Config) *MusicService {
	return &MusicService{db: db, cfg: cfg}
}

func (s *MusicService) List(page, pageSize int) (*model.MusicListResponse, error) {
	if page < 1 {
		page = 1
	}
	if pageSize < 1 || pageSize > 100 {
		pageSize = 20
	}

	items, total, err := s.db.ListMusic(page, pageSize)
	if err != nil {
		return nil, err
	}
	if items == nil {
		items = []model.Music{}
	}
	return &model.MusicListResponse{Total: total, Items: items}, nil
}

func (s *MusicService) Get(id int64) (*model.Music, error) {
	return s.db.GetMusic(id)
}

func (s *MusicService) Search(query string, page, pageSize int) (*model.MusicListResponse, error) {
	if page < 1 {
		page = 1
	}
	if pageSize < 1 || pageSize > 100 {
		pageSize = 20
	}

	items, total, err := s.db.SearchMusic(query, page, pageSize)
	if err != nil {
		return nil, err
	}
	if items == nil {
		items = []model.Music{}
	}
	return &model.MusicListResponse{Total: total, Items: items}, nil
}

func (s *MusicService) ListGenres() ([]string, error) {
	return s.db.ListGenres()
}

func (s *MusicService) ListByGenre(genre string, page, pageSize int) (*model.MusicListResponse, error) {
	if page < 1 {
		page = 1
	}
	if pageSize < 1 || pageSize > 100 {
		pageSize = 20
	}

	items, total, err := s.db.ListByGenre(genre, page, pageSize)
	if err != nil {
		return nil, err
	}
	if items == nil {
		items = []model.Music{}
	}
	return &model.MusicListResponse{Total: total, Items: items}, nil
}

func (s *MusicService) Upload(file io.Reader, fileName string) (*model.Music, error) {
	ext := strings.ToLower(filepath.Ext(fileName))
	supportedExts := map[string]bool{".mp3": true, ".wav": true, ".flac": true, ".ogg": true, ".m4a": true, ".aac": true}
	if !supportedExts[ext] {
		return nil, fmt.Errorf("unsupported file type: %s", ext)
	}

	fileName = sanitizeFileName(fileName)
	filePath := filepath.Join(s.cfg.Storage.MusicDir, fileName)

	if err := os.MkdirAll(s.cfg.Storage.MusicDir, 0755); err != nil {
		return nil, fmt.Errorf("create music directory: %w", err)
	}

	outFile, err := os.Create(filePath)
	if err != nil {
		return nil, fmt.Errorf("create file: %w", err)
	}
	defer outFile.Close()

	written, err := io.Copy(outFile, file)
	if err != nil {
		return nil, fmt.Errorf("write file: %w", err)
	}

	m := &model.Music{
		Title:    strings.TrimSuffix(fileName, ext),
		FileName: fileName,
		FileSize: written,
		FileType: ext,
	}

	if ext == ".mp3" {
		s.parseMP3Metadata(filePath, m)
	}

	if err := s.db.CreateMusic(m); err != nil {
		return nil, fmt.Errorf("save to database: %w", err)
	}

	return m, nil
}

func (s *MusicService) parseMP3Metadata(filePath string, m *model.Music) {
	tag, err := id3v2.Open(filePath, id3v2.Options{Parse: true})
	if err != nil {
		return
	}
	defer tag.Close()

	if tag.Title() != "" {
		m.Title = tag.Title()
	}
	if tag.Artist() != "" {
		m.Artist = tag.Artist()
	}
	if tag.Album() != "" {
		m.Album = tag.Album()
	}
	if tag.Genre() != "" {
		m.Genre = tag.Genre()
	}
}

func (s *MusicService) Stream(id int64) (*model.StreamInfo, error) {
	m, err := s.db.GetMusic(id)
	if err != nil {
		return nil, err
	}

	return &model.StreamInfo{
		ID:       m.ID,
		Title:    m.Title,
		Artist:   m.Artist,
		Duration: m.Duration,
		URL:      fmt.Sprintf("/api/music/%d/file", m.ID),
		CoverURL: m.CoverURL,
	}, nil
}

func (s *MusicService) GetFilePath(id int64) (string, error) {
	m, err := s.db.GetMusic(id)
	if err != nil {
		return "", err
	}
	return filepath.Join(s.cfg.Storage.MusicDir, m.FileName), nil
}

func (s *MusicService) ScanDirectory(dir string) ([]model.Music, error) {
	if err := os.MkdirAll(dir, 0755); err != nil {
		return nil, fmt.Errorf("create directory: %w", err)
	}

	entries, err := os.ReadDir(dir)
	if err != nil {
		return nil, fmt.Errorf("read directory: %w", err)
	}

	supportedExts := map[string]bool{".mp3": true, ".wav": true, ".flac": true, ".ogg": true, ".m4a": true, ".aac": true}
	var imported []model.Music

	for _, entry := range entries {
		if entry.IsDir() {
			continue
		}
		ext := strings.ToLower(filepath.Ext(entry.Name()))
		if !supportedExts[ext] {
			continue
		}

		info, err := entry.Info()
		if err != nil {
			continue
		}

		filePath := filepath.Join(dir, entry.Name())
		m := &model.Music{
			Title:    strings.TrimSuffix(entry.Name(), ext),
			FileName: entry.Name(),
			FileSize: info.Size(),
			FileType: ext,
		}

		if ext == ".mp3" {
			s.parseMP3Metadata(filePath, m)
		}

		existing, _, err := s.db.SearchMusic(m.FileName, 1, 1)
		if err == nil && len(existing) > 0 && existing[0].FileName == m.FileName {
			continue
		}

		if err := s.db.CreateMusic(m); err != nil {
			continue
		}
		imported = append(imported, *m)
	}

	return imported, nil
}

func sanitizeFileName(name string) string {
	name = filepath.Base(name)
	name = strings.ReplaceAll(name, " ", "_")
	now := time.Now()
	ts := strconv.FormatInt(now.Unix(), 10)
	ext := filepath.Ext(name)
	base := strings.TrimSuffix(name, ext)
	return base + "_" + ts + ext
}