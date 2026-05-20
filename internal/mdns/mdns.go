package mdns

import (
	"fmt"
	"log"
	"net"
	"os"
	"strings"
	"time"

	hashicorpMDNS "github.com/hashicorp/mdns"

	"music-server/internal/config"
)

type Service struct {
	server *hashicorpMDNS.Server
	cfg    *config.MDNSConfig
	port   int
}

type DiscoveredService struct {
	Name      string   `json:"name"`
	Host      string   `json:"host"`
	AddrV4    string   `json:"addr_v4"`
	AddrV6    string   `json:"addr_v6"`
	Port      int      `json:"port"`
	Info      []string `json:"info"`
}

func NewService(cfg *config.MDNSConfig, port int) *Service {
	return &Service{cfg: cfg, port: port}
}

func (s *Service) Start() error {
	if !s.cfg.Enabled {
		log.Println("mDNS disabled")
		return nil
	}

	host, _ := os.Hostname()
	if host == "" || !isFQDN(host) {
		host = "musicflow."
	}

	ips := getLocalIPs()

	info := s.cfg.Info
	if info == nil {
		info = []string{}
	}
	info = append(info, fmt.Sprintf("port=%d", s.port))

	service, err := hashicorpMDNS.NewMDNSService(
		s.cfg.ServiceName,
		s.cfg.ServiceType,
		s.cfg.Domain,
		host,
		s.port,
		ips,
		info,
	)
	if err != nil {
		return fmt.Errorf("create mDNS service: %w", err)
	}

	server, err := hashicorpMDNS.NewServer(&hashicorpMDNS.Config{Zone: service})
	if err != nil {
		return fmt.Errorf("start mDNS server: %w", err)
	}

	s.server = server
	log.Printf("mDNS service registered: %s.%s.local. on port %d (IPs: %v)", s.cfg.ServiceName, s.cfg.ServiceType, s.port, ips)
	return nil
}

func isFQDN(host string) bool {
	return len(host) > 0 && host[len(host)-1] == '.' && len(strings.Split(host, ".")) >= 3
}

func getLocalIPs() []net.IP {
	var ips []net.IP
	ifaces, err := net.Interfaces()
	if err != nil {
		return nil
	}
	for _, iface := range ifaces {
		if iface.Flags&net.FlagUp == 0 || iface.Flags&net.FlagLoopback != 0 {
			continue
		}
		addrs, err := iface.Addrs()
		if err != nil {
			continue
		}
		for _, addr := range addrs {
			ipNet, ok := addr.(*net.IPNet)
			if !ok || ipNet.IP.IsLoopback() || ipNet.IP.IsLinkLocalUnicast() {
				continue
			}
			if ipNet.IP.To4() != nil {
				ips = append(ips, ipNet.IP)
			}
		}
	}
	return ips
}

func (s *Service) Shutdown() {
	if s.server != nil {
		s.server.Shutdown()
		log.Println("mDNS server shutdown")
	}
}

func Lookup(serviceType string, timeout time.Duration) ([]DiscoveredService, error) {
	entriesCh := make(chan *hashicorpMDNS.ServiceEntry, 16)

	var results []DiscoveredService

	done := make(chan bool)
	go func() {
		for entry := range entriesCh {
			ds := DiscoveredService{
				Name:  entry.Name,
				Host:  entry.Host,
				Port:  entry.Port,
				Info:  entry.InfoFields,
			}
			if entry.AddrV4 != nil {
				ds.AddrV4 = entry.AddrV4.String()
			}
			if entry.AddrV6 != nil {
				ds.AddrV6 = entry.AddrV6.String()
			}
			results = append(results, ds)
		}
		done <- true
	}()

	params := &hashicorpMDNS.QueryParam{
		Service:             serviceType,
		Domain:              "local",
		Timeout:             timeout,
		Entries:             entriesCh,
		WantUnicastResponse: false,
	}

	if err := hashicorpMDNS.Query(params); err != nil {
		close(entriesCh)
		return nil, fmt.Errorf("mDNS query: %w", err)
	}

	close(entriesCh)
	<-done
	return results, nil
}

func LookupOnInterface(serviceType string, ifaceName string, timeout time.Duration) ([]DiscoveredService, error) {
	entriesCh := make(chan *hashicorpMDNS.ServiceEntry, 16)

	var results []DiscoveredService

	done := make(chan bool)
	go func() {
		for entry := range entriesCh {
			ds := DiscoveredService{
				Name:  entry.Name,
				Host:  entry.Host,
				Port:  entry.Port,
				Info:  entry.InfoFields,
			}
			if entry.AddrV4 != nil {
				ds.AddrV4 = entry.AddrV4.String()
			}
			if entry.AddrV6 != nil {
				ds.AddrV6 = entry.AddrV6.String()
			}
			results = append(results, ds)
		}
		done <- true
	}()

	iface, err := net.InterfaceByName(ifaceName)
	if err != nil {
		close(entriesCh)
		return nil, fmt.Errorf("get interface %s: %w", ifaceName, err)
	}

	params := &hashicorpMDNS.QueryParam{
		Service:             serviceType,
		Domain:              "local",
		Timeout:             timeout,
		Interface:           iface,
		Entries:             entriesCh,
		WantUnicastResponse: false,
	}

	if err := hashicorpMDNS.Query(params); err != nil {
		close(entriesCh)
		return nil, fmt.Errorf("mDNS query on %s: %w", ifaceName, err)
	}

	close(entriesCh)
	<-done
	return results, nil
}

func ListInterfaces() ([]InterfaceInfo, error) {
	ifaces, err := net.Interfaces()
	if err != nil {
		return nil, err
	}

	var result []InterfaceInfo
	for _, i := range ifaces {
		addrs, _ := i.Addrs()
		var addrStrs []string
		for _, a := range addrs {
			addrStrs = append(addrStrs, a.String())
		}
		result = append(result, InterfaceInfo{
			Name:  i.Name,
			Index: i.Index,
			MTU:   i.MTU,
			Flags: i.Flags.String(),
			Addrs: addrStrs,
		})
	}
	return result, nil
}

type InterfaceInfo struct {
	Name  string   `json:"name"`
	Index int      `json:"index"`
	MTU   int      `json:"mtu"`
	Flags string   `json:"flags"`
	Addrs []string `json:"addrs"`
}