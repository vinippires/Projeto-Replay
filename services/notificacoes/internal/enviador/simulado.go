// Package enviador traz implementações de dominio.Enviador.
package enviador

import (
	"context"
	"errors"
	"log/slog"
	"strings"
	"time"
)

// Simulado imita um provedor de e-mail lento. Endereços terminados em
// "@falha.com" sempre falham, o que ajuda a demonstrar falhas parciais.
type Simulado struct {
	latencia time.Duration
}

// NovoSimulado cria um enviador que demora "latencia" por envio.
func NovoSimulado(latencia time.Duration) *Simulado {
	return &Simulado{latencia: latencia}
}

// Enviar espera a latência simulada, respeitando o cancelamento do contexto.
func (s *Simulado) Enviar(ctx context.Context, destinatario, assunto, _ string) error {
	select {
	case <-time.After(s.latencia):
	case <-ctx.Done():
		return ctx.Err()
	}
	if strings.HasSuffix(destinatario, "@falha.com") {
		return errors.New("caixa de entrada indisponível")
	}
	slog.Info("notificação enviada", "para", destinatario, "assunto", assunto)
	return nil
}
