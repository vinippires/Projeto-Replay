// Comando notificacoes sobe o servidor gRPC do serviço de notificações.
package main

import (
	"context"
	"flag"
	"log/slog"
	"net"
	"os"
	"os/signal"
	"strconv"
	"syscall"
	"time"

	"google.golang.org/grpc"
	"google.golang.org/grpc/credentials/insecure"
	"google.golang.org/grpc/health"
	healthpb "google.golang.org/grpc/health/grpc_health_v1"
	"google.golang.org/grpc/reflection"

	pb "github.com/vinippires/Projeto-Replay/services/notificacoes/gen/replay/notificacao/v1"
	"github.com/vinippires/Projeto-Replay/services/notificacoes/internal/dominio"
	"github.com/vinippires/Projeto-Replay/services/notificacoes/internal/enviador"
	"github.com/vinippires/Projeto-Replay/services/notificacoes/internal/grpcserver"
)

func main() {
	healthcheck := flag.Bool("healthcheck", false, "consulta a saúde do servidor local e sai")
	flag.Parse()

	porta := env("PORT", "50051")
	if *healthcheck {
		os.Exit(verificarSaude(porta))
	}
	if err := executar(porta); err != nil {
		slog.Error("falha ao executar", "erro", err)
		os.Exit(1)
	}
}

func executar(porta string) error {
	ctx, parar := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer parar()

	lis, err := net.Listen("tcp", ":"+porta)
	if err != nil {
		return err
	}

	latencia := time.Duration(envInt("LATENCIA_ENVIO_MS", 200)) * time.Millisecond
	servico := dominio.NovoServico(enviador.NovoSimulado(latencia), envInt("CONCORRENCIA", 10))

	srv := grpc.NewServer()
	pb.RegisterNotificacaoServiceServer(srv, grpcserver.Novo(servico))

	saude := health.NewServer()
	saude.SetServingStatus("", healthpb.HealthCheckResponse_SERVING)
	saude.SetServingStatus(pb.NotificacaoService_ServiceDesc.ServiceName, healthpb.HealthCheckResponse_SERVING)
	healthpb.RegisterHealthServer(srv, saude)
	reflection.Register(srv)

	erro := make(chan error, 1)
	go func() { erro <- srv.Serve(lis) }()
	slog.Info("serviço de notificações no ar", "porta", porta)

	select {
	case <-ctx.Done():
		slog.Info("encerrando com elegância")
		saude.Shutdown()
		parou := make(chan struct{})
		go func() { srv.GracefulStop(); close(parou) }()
		select {
		case <-parou:
		case <-time.After(10 * time.Second):
			srv.Stop()
		}
		return nil
	case err := <-erro:
		return err
	}
}

// verificarSaude é usado pelo healthcheck do Docker (a imagem não tem curl).
func verificarSaude(porta string) int {
	conn, err := grpc.NewClient("localhost:"+porta, grpc.WithTransportCredentials(insecure.NewCredentials()))
	if err != nil {
		return 1
	}
	defer conn.Close()
	ctx, cancelar := context.WithTimeout(context.Background(), 2*time.Second)
	defer cancelar()
	resp, err := healthpb.NewHealthClient(conn).Check(ctx, &healthpb.HealthCheckRequest{})
	if err != nil || resp.GetStatus() != healthpb.HealthCheckResponse_SERVING {
		return 1
	}
	return 0
}

func env(nome, padrao string) string {
	if v := os.Getenv(nome); v != "" {
		return v
	}
	return padrao
}

func envInt(nome string, padrao int) int {
	if v, err := strconv.Atoi(os.Getenv(nome)); err == nil {
		return v
	}
	return padrao
}
