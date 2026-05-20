package router

import (
	"music-server/internal/config"
	"music-server/internal/handler"

	"github.com/gin-gonic/gin"
)

func Setup(engine *gin.Engine, musicH *handler.MusicHandler, mdnsH *handler.MDNSHandler, cfg *config.Config) {
	engine.Use(corsMiddleware(cfg))

	api := engine.Group("/api")
	{
		api.GET("/music", musicH.List)
		api.GET("/music/:id", musicH.Get)
		api.GET("/music/:id/stream", musicH.Stream)
		api.GET("/music/:id/file", musicH.StreamFile)
		api.POST("/music/upload", musicH.Upload)
		api.GET("/music/search", musicH.Search)
		api.GET("/genres", musicH.ListGenres)
		api.GET("/genres/:genre", musicH.ListByGenre)
		api.POST("/music/scan", musicH.Scan)

		api.GET("/mdns/status", mdnsH.Status)
		api.GET("/mdns/lookup", mdnsH.Lookup)
		api.GET("/mdns/lookup/:iface", mdnsH.LookupOnInterface)
		api.GET("/mdns/interfaces", mdnsH.ListInterfaces)
	}

	engine.Static("/static", "./static")
	engine.Static("/frontend", "./frontend")
	engine.GET("/", func(c *gin.Context) {
		c.File("./frontend/index.html")
	})
}

func corsMiddleware(cfg *config.Config) gin.HandlerFunc {
	return func(c *gin.Context) {
		origin := c.GetHeader("Origin")
		allowed := false
		for _, o := range cfg.CORS.AllowedOrigins {
			if o == "*" || o == origin {
				allowed = true
				break
			}
		}
		if allowed {
			c.Header("Access-Control-Allow-Origin", origin)
			c.Header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
			c.Header("Access-Control-Allow-Headers", "Content-Type, Authorization, Range")
			c.Header("Access-Control-Expose-Headers", "Content-Range, Content-Length")
			c.Header("Access-Control-Max-Age", "86400")
		}
		if c.Request.Method == "OPTIONS" {
			c.AbortWithStatus(204)
			return
		}
		c.Next()
	}
}