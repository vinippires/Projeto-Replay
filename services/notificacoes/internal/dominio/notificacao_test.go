package dominio

import (
	"context"
	"errors"
	"sync"
	"sync/atomic"
	"testing"
	"time"
)

// enviadorFalso permite controlar o comportamento de cada envio nos testes.
type enviadorFalso struct {
	falhaPara string
	espera    time.Duration
	ativos    atomic.Int32
	maximo    atomic.Int32
	mu        sync.Mutex
	chamados  []string
}

func (e *enviadorFalso) Enviar(ctx context.Context, destinatario, _, _ string) error {
	atual := e.ativos.Add(1)
	defer e.ativos.Add(-1)
	for {
		m := e.maximo.Load()
		if atual <= m || e.maximo.CompareAndSwap(m, atual) {
			break
		}
	}
	if e.espera > 0 {
		select {
		case <-time.After(e.espera):
		case <-ctx.Done():
			return ctx.Err()
		}
	}
	e.mu.Lock()
	e.chamados = append(e.chamados, destinatario)
	e.mu.Unlock()
	if destinatario == e.falhaPara {
		return errors.New("falha simulada")
	}
	return nil
}

func TestNotificar_Validacao(t *testing.T) {
	casos := []struct {
		nome string
		n    Notificacao
		erro error
	}{
		{"sem destinatários", Notificacao{Mensagem: "oi"}, ErrSemDestinatarios},
		{"mensagem vazia", Notificacao{Destinatarios: []string{"a@b.com"}}, ErrMensagemVazia},
		{"e-mail inválido", Notificacao{Destinatarios: []string{"nao-e-email"}, Mensagem: "oi"}, ErrEmailInvalido},
	}
	for _, c := range casos {
		t.Run(c.nome, func(t *testing.T) {
			s := NovoServico(&enviadorFalso{}, 2)
			_, err := s.Notificar(context.Background(), c.n)
			if !errors.Is(err, c.erro) {
				t.Fatalf("esperava %v, veio %v", c.erro, err)
			}
			if !errors.Is(err, ErrEntradaInvalida) {
				t.Fatalf("todo erro de validação deve embrulhar ErrEntradaInvalida, veio %v", err)
			}
		})
	}
}

func TestNotificar_Sucesso(t *testing.T) {
	s := NovoServico(&enviadorFalso{}, 2)
	res, err := s.Notificar(context.Background(), Notificacao{
		Destinatarios: []string{"a@x.com", "b@x.com", "c@x.com"},
		Assunto:       "Novo CD",
		Mensagem:      "Chegou um anúncio na sua cidade",
	})
	if err != nil {
		t.Fatalf("erro inesperado: %v", err)
	}
	if res.Enviados != 3 || len(res.Falhas) != 0 {
		t.Fatalf("resultado inesperado: %+v", res)
	}
}

func TestNotificar_FalhaParcialNaoDerrubaAChamada(t *testing.T) {
	s := NovoServico(&enviadorFalso{falhaPara: "b@x.com"}, 2)
	res, err := s.Notificar(context.Background(), Notificacao{
		Destinatarios: []string{"a@x.com", "b@x.com", "c@x.com"},
		Mensagem:      "oi",
	})
	if err != nil {
		t.Fatalf("falha individual não deve virar erro: %v", err)
	}
	if res.Enviados != 2 || len(res.Falhas) != 1 || res.Falhas[0] != "b@x.com" {
		t.Fatalf("resultado inesperado: %+v", res)
	}
}

func TestNotificar_RespeitaOPrazo(t *testing.T) {
	s := NovoServico(&enviadorFalso{espera: 5 * time.Second}, 2)
	ctx, cancelar := context.WithTimeout(context.Background(), 50*time.Millisecond)
	defer cancelar()

	inicio := time.Now()
	_, err := s.Notificar(ctx, Notificacao{
		Destinatarios: []string{"a@x.com", "b@x.com", "c@x.com", "d@x.com"},
		Mensagem:      "oi",
	})
	if !errors.Is(err, context.DeadlineExceeded) {
		t.Fatalf("esperava DeadlineExceeded, veio %v", err)
	}
	if d := time.Since(inicio); d > time.Second {
		t.Fatalf("não respeitou o prazo, levou %v", d)
	}
}

func TestNotificar_LimitaAConcorrencia(t *testing.T) {
	env := &enviadorFalso{espera: 20 * time.Millisecond}
	s := NovoServico(env, 3)
	dest := make([]string, 12)
	for i := range dest {
		dest[i] = "u" + string(rune('a'+i)) + "@x.com"
	}
	if _, err := s.Notificar(context.Background(), Notificacao{Destinatarios: dest, Mensagem: "oi"}); err != nil {
		t.Fatalf("erro inesperado: %v", err)
	}
	if m := env.maximo.Load(); m > 3 {
		t.Fatalf("passou do limite de 3 envios simultâneos, chegou a %d", m)
	}
}
