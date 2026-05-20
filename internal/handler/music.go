package handler

import (
	"fmt"
	"net/http"
	"os"
	"path/filepath"
	"strconv"
	"strings"

	"music-server/internal/model"
	"music-server/internal/service"

	"github.com/gin-gonic/gin"
)

type MusicHandler struct {
	svc *service.MusicService
}

func NewMusicHandler(svc *service.MusicService) *MusicHandler {
	return &MusicHandler{svc: svc}
}

type response struct {
	Code    int         `json:"code"`
	Message string      `json:"message"`
	Data    interface{} `json:"data,omitempty"`
}

func successResponse(c *gin.Context, data interface{}) {
	c.JSON(http.StatusOK, response{Code: 0, Message: "success", Data: data})
}

func errorResponse(c *gin.Context, status int, msg string) {
	c.JSON(status, response{Code: status, Message: msg})
}

func (h *MusicHandler) List(c *gin.Context) {
	page, _ := strconv.Atoi(c.DefaultQuery("page", "1"))
	pageSize, _ := strconv.Atoi(c.DefaultQuery("page_size", "20"))

	result, err := h.svc.List(page, pageSize)
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, err.Error())
		return
	}
	successResponse(c, result)
}

func (h *MusicHandler) Get(c *gin.Context) {
	id, err := strconv.ParseInt(c.Param("id"), 10, 64)
	if err != nil {
		errorResponse(c, http.StatusBadRequest, "invalid id")
		return
	}

	m, err := h.svc.Get(id)
	if err != nil {
		errorResponse(c, http.StatusNotFound, "music not found")
		return
	}
	successResponse(c, m)
}

func (h *MusicHandler) Search(c *gin.Context) {
	query := c.Query("q")
	if query == "" {
		errorResponse(c, http.StatusBadRequest, "search query is required")
		return
	}

	page, _ := strconv.Atoi(c.DefaultQuery("page", "1"))
	pageSize, _ := strconv.Atoi(c.DefaultQuery("page_size", "20"))

	result, err := h.svc.Search(query, page, pageSize)
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, err.Error())
		return
	}
	successResponse(c, result)
}

func (h *MusicHandler) Stream(c *gin.Context) {
	id, err := strconv.ParseInt(c.Param("id"), 10, 64)
	if err != nil {
		errorResponse(c, http.StatusBadRequest, "invalid id")
		return
	}

	info, err := h.svc.Stream(id)
	if err != nil {
		errorResponse(c, http.StatusNotFound, "music not found")
		return
	}
	successResponse(c, info)
}

func (h *MusicHandler) StreamFile(c *gin.Context) {
	id, err := strconv.ParseInt(c.Param("id"), 10, 64)
	if err != nil {
		errorResponse(c, http.StatusBadRequest, "invalid id")
		return
	}

	filePath, err := h.svc.GetFilePath(id)
	if err != nil {
		errorResponse(c, http.StatusNotFound, "music not found")
		return
	}

	if _, err := os.Stat(filePath); os.IsNotExist(err) {
		errorResponse(c, http.StatusNotFound, "file not found")
		return
	}

	ext := strings.ToLower(filepath.Ext(filePath))
	contentType := "audio/mpeg"
	switch ext {
	case ".wav":
		contentType = "audio/wav"
	case ".flac":
		contentType = "audio/flac"
	case ".ogg":
		contentType = "audio/ogg"
	case ".m4a", ".aac":
		contentType = "audio/aac"
	default:
		contentType = "audio/mpeg"
	}

	c.Header("Content-Type", contentType)
	c.Header("Accept-Ranges", "bytes")
	c.Header("Cache-Control", "no-cache")
	c.Header("Transfer-Encoding", "chunked")

	rangeHeader := c.GetHeader("Range")
	if rangeHeader != "" {
		h.streamWithRange(c, filePath, contentType, rangeHeader)
		return
	}

	c.File(filePath)
}

func (h *MusicHandler) streamWithRange(c *gin.Context, filePath string, contentType, rangeHeader string) {
	info, err := os.Stat(filePath)
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, "file stat error")
		return
	}
	fileSize := info.Size()

	rangeHeader = strings.Replace(rangeHeader, "bytes=", "", 1)
	parts := strings.Split(rangeHeader, "-")
	start, _ := strconv.ParseInt(parts[0], 10, 64)
	var end int64
	if parts[1] == "" {
		end = fileSize - 1
	} else {
		end, _ = strconv.ParseInt(parts[1], 10, 64)
	}

	if start >= fileSize || end >= fileSize {
		c.Header("Content-Range", fmt.Sprintf("bytes */%d", fileSize))
		c.Status(http.StatusRequestedRangeNotSatisfiable)
		return
	}

	c.Header("Content-Range", fmt.Sprintf("bytes %d-%d/%d", start, end, fileSize))
	c.Header("Content-Length", strconv.FormatInt(end-start+1, 10))
	c.Header("Content-Type", contentType)
	c.Status(http.StatusPartialContent)
	c.File(filePath)
}

func (h *MusicHandler) Upload(c *gin.Context) {
	file, err := c.FormFile("file")
	if err != nil {
		errorResponse(c, http.StatusBadRequest, "file is required")
		return
	}

	src, err := file.Open()
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, "open file error")
		return
	}
	defer src.Close()

	m, err := h.svc.Upload(src, file.Filename)
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, err.Error())
		return
	}
	successResponse(c, m)
}

func (h *MusicHandler) ListGenres(c *gin.Context) {
	genres, err := h.svc.ListGenres()
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, err.Error())
		return
	}
	if genres == nil {
		genres = []string{}
	}
	successResponse(c, genres)
}

func (h *MusicHandler) ListByGenre(c *gin.Context) {
	genre := c.Param("genre")
	page, _ := strconv.Atoi(c.DefaultQuery("page", "1"))
	pageSize, _ := strconv.Atoi(c.DefaultQuery("page_size", "20"))

	result, err := h.svc.ListByGenre(genre, page, pageSize)
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, err.Error())
		return
	}
	successResponse(c, result)
}

func (h *MusicHandler) Scan(c *gin.Context) {
	dir := c.DefaultQuery("dir", "")
	if dir == "" {
		errorResponse(c, http.StatusBadRequest, "dir parameter is required")
		return
	}

	imported, err := h.svc.ScanDirectory(dir)
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, err.Error())
		return
	}
	if imported == nil {
		imported = []model.Music{}
	}
	successResponse(c, imported)
}