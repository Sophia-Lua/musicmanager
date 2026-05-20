package database

import (
	"database/sql"
	"fmt"
	"os"
	"path/filepath"

	_ "github.com/mattn/go-sqlite3"

	"music-server/internal/model"
)

type DB struct {
	*sql.DB
}

func Init(dbPath string) (*DB, error) {
	dir := filepath.Dir(dbPath)
	if err := os.MkdirAll(dir, 0755); err != nil {
		return nil, fmt.Errorf("create db directory: %w", err)
	}

	db, err := sql.Open("sqlite3", dbPath+"?_journal_mode=WAL")
	if err != nil {
		return nil, fmt.Errorf("open database: %w", err)
	}

	if err := db.Ping(); err != nil {
		return nil, fmt.Errorf("ping database: %w", err)
	}

	d := &DB{db}
	if err := d.createTables(); err != nil {
		return nil, fmt.Errorf("create tables: %w", err)
	}

	return d, nil
}

func (db *DB) createTables() error {
	sql := `
	CREATE TABLE IF NOT EXISTS music (
		id INTEGER PRIMARY KEY AUTOINCREMENT,
		title TEXT NOT NULL,
		artist TEXT DEFAULT '',
		album TEXT DEFAULT '',
		genre TEXT DEFAULT '',
		duration INTEGER DEFAULT 0,
		file_name TEXT NOT NULL UNIQUE,
		file_size INTEGER DEFAULT 0,
		file_type TEXT DEFAULT '',
		cover_url TEXT DEFAULT '',
		created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
		updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
	);
	CREATE INDEX IF NOT EXISTS idx_music_title ON music(title);
	CREATE INDEX IF NOT EXISTS idx_music_artist ON music(artist);
	CREATE INDEX IF NOT EXISTS idx_music_album ON music(album);
	CREATE INDEX IF NOT EXISTS idx_music_genre ON music(genre);
	`
	_, err := db.Exec(sql)
	return err
}

func (db *DB) Seed() error {
	var count int64
	err := db.QueryRow("SELECT COUNT(*) FROM music").Scan(&count)
	if err != nil || count > 0 {
		return err
	}

	samples := []model.Music{
		{Title: "星空漫步", Artist: "夜行者", Album: "宇宙之旅", Genre: "电子", Duration: 240, FileName: "demo1.mp3", FileSize: 5000000, FileType: ".mp3"},
		{Title: "晨光之歌", Artist: "林间鸟", Album: "自然之声", Genre: "民谣", Duration: 180, FileName: "demo2.mp3", FileSize: 3000000, FileType: ".mp3"},
		{Title: "海浪节奏", Artist: "深海乐团", Album: "蓝色幻想", Genre: "电子", Duration: 320, FileName: "demo3.mp3", FileSize: 8000000, FileType: ".mp3"},
		{Title: "城市脉搏", Artist: "都市之声", Album: "霓虹之夜", Genre: "摇滚", Duration: 260, FileName: "demo4.mp3", FileSize: 6000000, FileType: ".mp3"},
		{Title: "秋日私语", Artist: "钢琴诗人", Album: "四季之歌", Genre: "古典", Duration: 200, FileName: "demo5.mp3", FileSize: 4000000, FileType: ".mp3"},
		{Title: "雨后彩虹", Artist: "彩虹乐队", Album: "天际之光", Genre: "流行", Duration: 210, FileName: "demo6.mp3", FileSize: 4500000, FileType: ".mp3"},
		{Title: "午夜爵士", Artist: "爵士猫", Album: "暗夜旋律", Genre: "爵士", Duration: 280, FileName: "demo7.mp3", FileSize: 5500000, FileType: ".mp3"},
		{Title: "风之旅人", Artist: "旅行者", Album: "远方", Genre: "民谣", Duration: 195, FileName: "demo8.mp3", FileSize: 3800000, FileType: ".mp3"},
		{Title: "数字心跳", Artist: "电子脉冲", Album: "赛博之城", Genre: "电子", Duration: 300, FileName: "demo9.mp3", FileSize: 7000000, FileType: ".mp3"},
		{Title: "山间回响", Artist: "山谷乐团", Album: "大地之音", Genre: "古典", Duration: 250, FileName: "demo10.mp3", FileSize: 5200000, FileType: ".mp3"},
		{Title: "月光舞曲", Artist: "月光猫", Album: "夜之舞", Genre: "爵士", Duration: 190, FileName: "demo11.mp3", FileSize: 3600000, FileType: ".mp3"},
		{Title: "青春纪念", Artist: "校园之声", Album: "成长之路", Genre: "流行", Duration: 220, FileName: "demo12.mp3", FileSize: 4800000, FileType: ".mp3"},
	}
	for _, s := range samples {
		_, err := db.Exec(
			"INSERT INTO music (title, artist, album, genre, duration, file_name, file_size, file_type) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
			s.Title, s.Artist, s.Album, s.Genre, s.Duration, s.FileName, s.FileSize, s.FileType,
		)
		if err != nil {
			return err
		}
	}
	return nil
}

func (db *DB) ListMusic(page, pageSize int) ([]model.Music, int64, error) {
	var total int64
	err := db.QueryRow("SELECT COUNT(*) FROM music").Scan(&total)
	if err != nil {
		return nil, 0, err
	}

	offset := (page - 1) * pageSize
	rows, err := db.Query(
		"SELECT id, title, artist, album, genre, duration, file_name, file_size, file_type, cover_url, created_at, updated_at FROM music ORDER BY created_at DESC LIMIT ? OFFSET ?",
		pageSize, offset,
	)
	if err != nil {
		return nil, 0, err
	}
	defer rows.Close()

	var items []model.Music
	for rows.Next() {
		var m model.Music
		if err := rows.Scan(&m.ID, &m.Title, &m.Artist, &m.Album, &m.Genre, &m.Duration, &m.FileName, &m.FileSize, &m.FileType, &m.CoverURL, &m.CreatedAt, &m.UpdatedAt); err != nil {
			return nil, 0, err
		}
		items = append(items, m)
	}
	return items, total, nil
}

func (db *DB) GetMusic(id int64) (*model.Music, error) {
	var m model.Music
	err := db.QueryRow(
		"SELECT id, title, artist, album, genre, duration, file_name, file_size, file_type, cover_url, created_at, updated_at FROM music WHERE id = ?",
		id,
	).Scan(&m.ID, &m.Title, &m.Artist, &m.Album, &m.Genre, &m.Duration, &m.FileName, &m.FileSize, &m.FileType, &m.CoverURL, &m.CreatedAt, &m.UpdatedAt)
	if err != nil {
		return nil, err
	}
	return &m, nil
}

func (db *DB) CreateMusic(m *model.Music) error {
	result, err := db.Exec(
		"INSERT INTO music (title, artist, album, genre, duration, file_name, file_size, file_type, cover_url) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
		m.Title, m.Artist, m.Album, m.Genre, m.Duration, m.FileName, m.FileSize, m.FileType, m.CoverURL,
	)
	if err != nil {
		return err
	}
	m.ID, err = result.LastInsertId()
	return err
}

func (db *DB) UpdateMusic(m *model.Music) error {
	_, err := db.Exec(
		"UPDATE music SET title=?, artist=?, album=?, genre=?, duration=?, cover_url=?, updated_at=CURRENT_TIMESTAMP WHERE id=?",
		m.Title, m.Artist, m.Album, m.Genre, m.Duration, m.CoverURL, m.ID,
	)
	return err
}

func (db *DB) SearchMusic(query string, page, pageSize int) ([]model.Music, int64, error) {
	var total int64
	err := db.QueryRow(
		"SELECT COUNT(*) FROM music WHERE title LIKE ? OR artist LIKE ? OR album LIKE ? OR genre LIKE ?",
		"%"+query+"%", "%"+query+"%", "%"+query+"%", "%"+query+"%",
	).Scan(&total)
	if err != nil {
		return nil, 0, err
	}

	offset := (page - 1) * pageSize
	rows, err := db.Query(
		"SELECT id, title, artist, album, genre, duration, file_name, file_size, file_type, cover_url, created_at, updated_at FROM music WHERE title LIKE ? OR artist LIKE ? OR album LIKE ? OR genre LIKE ? ORDER BY created_at DESC LIMIT ? OFFSET ?",
		"%"+query+"%", "%"+query+"%", "%"+query+"%", "%"+query+"%", pageSize, offset,
	)
	if err != nil {
		return nil, 0, err
	}
	defer rows.Close()

	var items []model.Music
	for rows.Next() {
		var m model.Music
		if err := rows.Scan(&m.ID, &m.Title, &m.Artist, &m.Album, &m.Genre, &m.Duration, &m.FileName, &m.FileSize, &m.FileType, &m.CoverURL, &m.CreatedAt, &m.UpdatedAt); err != nil {
			return nil, 0, err
		}
		items = append(items, m)
	}
	return items, total, nil
}

func (db *DB) ListByGenre(genre string, page, pageSize int) ([]model.Music, int64, error) {
	var total int64
	err := db.QueryRow("SELECT COUNT(*) FROM music WHERE genre = ?", genre).Scan(&total)
	if err != nil {
		return nil, 0, err
	}

	offset := (page - 1) * pageSize
	rows, err := db.Query(
		"SELECT id, title, artist, album, genre, duration, file_name, file_size, file_type, cover_url, created_at, updated_at FROM music WHERE genre = ? ORDER BY created_at DESC LIMIT ? OFFSET ?",
		genre, pageSize, offset,
	)
	if err != nil {
		return nil, 0, err
	}
	defer rows.Close()

	var items []model.Music
	for rows.Next() {
		var m model.Music
		if err := rows.Scan(&m.ID, &m.Title, &m.Artist, &m.Album, &m.Genre, &m.Duration, &m.FileName, &m.FileSize, &m.FileType, &m.CoverURL, &m.CreatedAt, &m.UpdatedAt); err != nil {
			return nil, 0, err
		}
		items = append(items, m)
	}
	return items, total, nil
}

func (db *DB) ListGenres() ([]string, error) {
	rows, err := db.Query("SELECT DISTINCT genre FROM music WHERE genre != '' ORDER BY genre")
	if err != nil {
		return nil, err
	}
	defer rows.Close()

	var genres []string
	for rows.Next() {
		var g string
		if err := rows.Scan(&g); err != nil {
			return nil, err
		}
		genres = append(genres, g)
	}
	return genres, nil
}