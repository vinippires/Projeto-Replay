// Package dominio contém a regra de negócio das notificações.
// É Go puro: não conhece gRPC, protobuf nem nenhum transporte.
package dominio

import (
	"context"
	"errors"
	"fmt"
	"net/mail"
	"sync"
)

// Erros do domínio. Quem chama usa errors.Is para decidir o que fazer.
var (
	ErrEntradaInvalida  = errors.New("entrada inválida")
	ErrSemDestinatarios = fmt.Errorf("%w: nenhum destinatário", ErrEntradaInvalida)
	ErrMensagemVazia    = fmt.Errorf("%w: mensagem vazia", ErrEntradaInvalida)
	ErrEmailInvalido    = fmt.Errorf("%w: e-mail inválido", ErrEntradaInvalida)
)

// Notificacao é a mensagem a ser enviada a vários destinatários.
type Notificacao struct {
	Destinatarios []string
	Assunto       string
	Mensagem      string
}

// Resultado resume os envios de uma notificação.
type Resultado struct {
	Enviados int
	Falhas   []string
}

// Enviador entrega uma mensagem a um destinatário. É declarada aqui, por
// quem a usa, e implementada fora do domínio (e-mail, push, simulação).
type Enviador interface {
	Enviar(ctx context.Context, destinatario, assunto, mensagem string) error
}

// Servico coordena os envios com concorrência limitada.
type Servico struct {
	enviador     Enviador
	concorrencia int
}

// NovoServico cria o serviço. Concorrência menor que 1 vira 1.
func NovoServico(e Enviador, concorrencia int) *Servico {
	if concorrencia < 1 {
		concorrencia = 1
	}
	return &Servico{enviador: e, concorrencia: concorrencia}
}

// Notificar envia a notificação a todos os destinatários, no máximo
// "concorrencia" ao mesmo tempo. Se o contexto acabar no meio, para de
// iniciar novos envios, espera os que já começaram e devolve o resultado
// parcial junto com o erro do contexto (use errors.Is).
func (s *Servico) Notificar(ctx context.Context, n Notificacao) (Resultado, error) {
	if err := validar(n); err != nil {
		return Resultado{}, err
	}

	var (
		mu  sync.Mutex
		wg  sync.WaitGroup
		res Resultado
	)
	vagas := make(chan struct{}, s.concorrencia)

loop:
	for _, d := range n.Destinatarios {
		select {
		case vagas <- struct{}{}:
		case <-ctx.Done():
			break loop
		}
		wg.Add(1)
		go func(destinatario string) {
			defer wg.Done()
			defer func() { <-vagas }()
			err := s.enviador.Enviar(ctx, destinatario, n.Assunto, n.Mensagem)
			mu.Lock()
			defer mu.Unlock()
			if err != nil {
				res.Falhas = append(res.Falhas, destinatario)
				return
			}
			res.Enviados++
		}(d)
	}
	wg.Wait()

	if err := ctx.Err(); err != nil {
		return res, fmt.Errorf("notificação interrompida: %w", err)
	}
	return res, nil
}

func validar(n Notificacao) error {
	if len(n.Destinatarios) == 0 {
		return ErrSemDestinatarios
	}
	if n.Mensagem == "" {
		return ErrMensagemVazia
	}
	for _, d := range n.Destinatarios {
		a, err := mail.ParseAddress(d)
		if err != nil || a.Address != d {
			return fmt.Errorf("destinatário %q: %w", d, ErrEmailInvalido)
		}
	}
	return nil
}
