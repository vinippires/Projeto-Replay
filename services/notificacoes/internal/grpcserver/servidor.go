// Package grpcserver adapta o domínio ao contrato gRPC.
package grpcserver

import (
	"context"
	"errors"

	"google.golang.org/grpc/codes"
	"google.golang.org/grpc/status"

	pb "github.com/vinippires/Projeto-Replay/services/notificacoes/gen/replay/notificacao/v1"
	"github.com/vinippires/Projeto-Replay/services/notificacoes/internal/dominio"
)

// Servidor implementa pb.NotificacaoServiceServer.
type Servidor struct {
	pb.UnimplementedNotificacaoServiceServer
	servico *dominio.Servico
}

// Novo cria o servidor gRPC sobre o serviço de domínio.
func Novo(s *dominio.Servico) *Servidor {
	return &Servidor{servico: s}
}

// EnviarNotificacao traduz a requisição, chama o domínio e converte os erros.
func (s *Servidor) EnviarNotificacao(ctx context.Context, req *pb.EnviarNotificacaoRequest) (*pb.EnviarNotificacaoResponse, error) {
	res, err := s.servico.Notificar(ctx, dominio.Notificacao{
		Destinatarios: req.GetDestinatarios(),
		Assunto:       req.GetAssunto(),
		Mensagem:      req.GetMensagem(),
	})
	if err != nil {
		return nil, paraStatus(err)
	}
	return &pb.EnviarNotificacaoResponse{
		Enviados: int32(res.Enviados),
		Falhas:   res.Falhas,
	}, nil
}

// paraStatus converte erros do domínio em códigos gRPC.
func paraStatus(err error) error {
	switch {
	case errors.Is(err, dominio.ErrEntradaInvalida):
		return status.Error(codes.InvalidArgument, err.Error())
	case errors.Is(err, context.DeadlineExceeded):
		return status.Error(codes.DeadlineExceeded, err.Error())
	case errors.Is(err, context.Canceled):
		return status.Error(codes.Canceled, err.Error())
	default:
		return status.Error(codes.Internal, "erro interno")
	}
}
