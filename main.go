package main

import (
	"fmt"
	"log"
	"os"
	"os/signal"
	"path/filepath"
	"syscall"

	"music-server/internal/config"
	"music-server/internal/database"
	"music-server/internal/handler"
	mdnsSvc "music-server/internal/mdns"
	"music-server/internal/router"
	"music-server/internal/service"

	"github.com/gin-gonic/gin"
)

func main() {
	configPath := "config.yaml"
	if len(os.Args) > 1 {
		configPath = os.Args[1]
	}

	cfg, err := config.Load(configPath)
	if err != nil {
		log.Fatalf("load config: %v", err)
	}

	if err := os.MkdirAll(filepath.Dir(cfg.Database.Path), 0755); err != nil {
		log.Fatalf("create db directory: %v", err)
	}
	if err := os.MkdirAll(cfg.Storage.MusicDir, 0755); err != nil {
		log.Fatalf("create music directory: %v", err)
	}

	db, err := database.Init(cfg.Database.Path)
	if err != nil {
		log.Fatalf("init database: %v", err)
	}
	defer db.Close()

	if err := db.Seed(); err != nil {
		log.Printf("seed database: %v", err)
	}

	musicSvc := service.NewMusicService(db, cfg)
	musicHandler := handler.NewMusicHandler(musicSvc)
	mdnsHandler := handler.NewMDNSHandler()

	mdnsService := mdnsSvc.NewService(&cfg.MDNS, cfg.Server.Port)
	if err := mdnsService.Start(); err != nil {
		log.Printf("mDNS start: %v", err)
	}

	gin.SetMode(gin.ReleaseMode)
	engine := gin.Default()

	router.Setup(engine, musicHandler, mdnsHandler, cfg)

	addr := fmt.Sprintf("%s:%d", cfg.Server.Host, cfg.Server.Port)

	quit := make(chan os.Signal, 1)
	signal.Notify(quit, syscall.SIGINT, syscall.SIGTERM)

	go func() {
		log.Printf("Music server starting on %s", addr)
		if err := engine.Run(addr); err != nil {
			log.Fatalf("server error: %v", err)
		}
	}()

	<-quit
	log.Println("Shutting down server...")
	mdnsService.Shutdown()
}