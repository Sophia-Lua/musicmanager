package handler

import (
	"net/http"
	"strconv"
	"time"

	mdnsService "music-server/internal/mdns"

	"github.com/gin-gonic/gin"
)

type MDNSHandler struct{}

func NewMDNSHandler() *MDNSHandler {
	return &MDNSHandler{}
}

func (h *MDNSHandler) Lookup(c *gin.Context) {
	serviceType := c.DefaultQuery("service", "_musicflow._tcp")
	timeoutSec, _ := strconv.Atoi(c.DefaultQuery("timeout", "3"))
	if timeoutSec < 1 || timeoutSec > 30 {
		timeoutSec = 3
	}
	timeout := time.Duration(timeoutSec) * time.Second

	results, err := mdnsService.Lookup(serviceType, timeout)
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, err.Error())
		return
	}
	if results == nil {
		results = []mdnsService.DiscoveredService{}
	}
	successResponse(c, results)
}

func (h *MDNSHandler) LookupOnInterface(c *gin.Context) {
	serviceType := c.DefaultQuery("service", "_musicflow._tcp")
	ifaceName := c.Param("iface")
	timeoutSec, _ := strconv.Atoi(c.DefaultQuery("timeout", "3"))
	if timeoutSec < 1 || timeoutSec > 30 {
		timeoutSec = 3
	}
	timeout := time.Duration(timeoutSec) * time.Second

	results, err := mdnsService.LookupOnInterface(serviceType, ifaceName, timeout)
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, err.Error())
		return
	}
	if results == nil {
		results = []mdnsService.DiscoveredService{}
	}
	successResponse(c, results)
}

func (h *MDNSHandler) ListInterfaces(c *gin.Context) {
	ifaces, err := mdnsService.ListInterfaces()
	if err != nil {
		errorResponse(c, http.StatusInternalServerError, err.Error())
		return
	}
	if ifaces == nil {
		ifaces = []mdnsService.InterfaceInfo{}
	}
	successResponse(c, ifaces)
}

func (h *MDNSHandler) Status(c *gin.Context) {
	successResponse(c, gin.H{
		"enabled":      true,
		"service_type": "_musicflow._tcp",
		"service_name": "MusicFlow",
	})
}