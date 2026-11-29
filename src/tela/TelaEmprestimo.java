package tela;

import com.mongodb.MongoException;
import conexion.Conexao;
import controller.ControllerEmprestimo;
import model.Aluno;
import model.Emprestimo;
import model.Livro;

import java.util.List;

// Tela de emprestimos. Escolhe aluno e livro pelo proprio ControllerEmprestimo (le direto no Mongo),
// sem usar a TelaAluno/TelaLivro.
public class TelaEmprestimo implements TelaEntidade {
    private final ControllerEmprestimo controller = new ControllerEmprestimo();
    private final Entrada entrada;

    public TelaEmprestimo(Entrada entrada) {
        this.entrada = entrada;
    }

    public void inserir() {
        do {
            System.out.println("\n=== INSERIR EMPRESTIMO ===");
            Aluno aluno = escolherAluno();
            if (aluno == null) {
                break;
            }
            Livro livro = escolherLivro();
            if (livro == null) {
                break;
            }

            Emprestimo emprestimo = new Emprestimo();
            emprestimo.setAluno(aluno);
            emprestimo.setLivro(livro);
            emprestimo.setDataEmprestimo(entrada.lerData("Data do emprestimo"));
            emprestimo.setDataPrevistaDevolucao(entrada.lerData("Data prevista de devolucao"));
            // Vazio = emprestimo em aberto (ainda nao devolvido).
            emprestimo.setDataDevolucao(entrada.lerDataOpcional("Data de devolucao"));

            try {
                Emprestimo inserido = controller.inserir(emprestimo);
                System.out.println("Emprestimo inserido: " + inserido);
            } catch (IllegalStateException | MongoException e) {
                System.out.println("Nao foi possivel inserir: " + mensagem(e));
            }
        } while (entrada.confirmar("Deseja inserir mais algum emprestimo?"));
    }

    public void atualizar() {
        do {
            System.out.println("\n=== ATUALIZAR EMPRESTIMO ===");
            Emprestimo emprestimo = escolher();
            if (emprestimo == null) {
                break;
            }

            if (entrada.confirmar("Alterar o aluno (atual: " + emprestimo.getAluno().getNome() + ")?")) {
                Aluno aluno = escolherAluno();
                if (aluno != null) {
                    emprestimo.setAluno(aluno);
                }
            }
            if (entrada.confirmar("Alterar o livro (atual: " + emprestimo.getLivro().getTitulo() + ")?")) {
                Livro livro = escolherLivro();
                if (livro != null) {
                    emprestimo.setLivro(livro);
                }
            }

            System.out.println("Aperte Enter para manter o valor atual.");
            emprestimo.setDataEmprestimo(entrada.editarData("Data do emprestimo", emprestimo.getDataEmprestimo()));
            emprestimo.setDataPrevistaDevolucao(
                    entrada.editarData("Data prevista de devolucao", emprestimo.getDataPrevistaDevolucao()));

            if (emprestimo.getDataDevolucao() == null) {
                if (entrada.confirmar("Registrar a devolucao agora?")) {
                    emprestimo.setDataDevolucao(entrada.lerData("Data da devolucao"));
                }
            } else {
                String devolucaoAtual = entrada.formatar(emprestimo.getDataDevolucao());
                if (entrada.confirmar("Alterar a data de devolucao (atual: " + devolucaoAtual + ")?")) {
                    emprestimo.setDataDevolucao(entrada.lerData("Nova data de devolucao"));
                } else if (entrada.confirmar("Remover a devolucao registrada (voltar para em aberto)?")) {
                    emprestimo.setDataDevolucao(null);
                }
            }

            try {
                // O controller devolve o documento relido do banco (item 7.d.7 do edital).
                Emprestimo atualizado = controller.atualizar(emprestimo);
                System.out.println("Emprestimo atualizado: " + atualizado);
            } catch (IllegalStateException | MongoException e) {
                System.out.println("Nao foi possivel atualizar: " + mensagem(e));
            }
        } while (entrada.confirmar("Deseja atualizar mais algum emprestimo?"));
    }

    public void remover() {
        do {
            System.out.println("\n=== REMOVER EMPRESTIMO ===");
            Emprestimo emprestimo = escolher();
            if (emprestimo == null) {
                break;
            }

            // "Nao" volta ao menu principal (item 7.c.5 do edital).
            if (!entrada.confirmar("Remover o emprestimo " + emprestimo.getIdEmprestimo() + "?")) {
                break;
            }

            try {
                controller.remover(emprestimo.getIdEmprestimo());
                System.out.println("Emprestimo removido.");
            } catch (IllegalStateException | MongoException e) {
                System.out.println("Nao foi possivel remover: " + mensagem(e));
            }
        } while (entrada.confirmar("Deseja remover mais algum emprestimo?"));
    }

    // Lista os emprestimos e devolve o escolhido, ou null se nao houver ou o usuario voltar.
    private Emprestimo escolher() {
        try {
            List<Emprestimo> emprestimos = controller.listar();
            if (emprestimos.isEmpty()) {
                System.out.println("Nenhum emprestimo cadastrado.");
                return null;
            }
            for (Emprestimo e : emprestimos) {
                String devolucao = e.getDataDevolucao() == null ? "pendente" : entrada.formatar(e.getDataDevolucao());
                System.out.println(e.getIdEmprestimo() + " - " + e.getAluno().getNome()
                        + " / " + e.getLivro().getTitulo() + " (devolucao: " + devolucao + ")");
            }
            while (true) {
                int id = entrada.lerInteiro("Digite o id do emprestimo (0 para voltar)");
                if (id == 0) {
                    return null;
                }
                Emprestimo emprestimo = controller.buscar(id);
                if (emprestimo != null) {
                    return emprestimo;
                }
                System.out.println("Emprestimo nao encontrado.");
            }
        } catch (IllegalStateException | MongoException e) {
            System.out.println("Erro ao acessar o banco: " + mensagem(e));
            return null;
        }
    }

    private Aluno escolherAluno() {
        try {
            List<Aluno> alunos = controller.listarAlunos();
            if (alunos.isEmpty()) {
                System.out.println("Nenhum aluno cadastrado.");
                return null;
            }
            for (Aluno a : alunos) {
                System.out.println(a.getIdAluno() + " - " + a.getNome() + " (" + a.getMatricula() + ")");
            }
            while (true) {
                int id = entrada.lerInteiro("Digite o id do aluno (0 para voltar)");
                if (id == 0) {
                    return null;
                }
                Aluno aluno = controller.buscarAluno(id);
                if (aluno != null) {
                    return aluno;
                }
                System.out.println("Aluno nao encontrado.");
            }
        } catch (IllegalStateException | MongoException e) {
            System.out.println("Erro ao acessar o banco: " + mensagem(e));
            return null;
        }
    }

    // Mostra quantos exemplares estao livres, para o usuario nao escolher um livro esgotado.
    // Quem decide e o controller (regra R4); aqui e so informacao.
    private Livro escolherLivro() {
        try {
            List<Livro> livros = controller.listarLivros();
            if (livros.isEmpty()) {
                System.out.println("Nenhum livro cadastrado.");
                return null;
            }
            for (Livro l : livros) {
                System.out.println(l.getIdLivro() + " - " + l.getTitulo() + " (" + l.getAutor() + ")"
                        + " - disponiveis: " + controller.contarDisponiveis(l));
            }
            while (true) {
                int id = entrada.lerInteiro("Digite o id do livro (0 para voltar)");
                if (id == 0) {
                    return null;
                }
                Livro livro = controller.buscarLivro(id);
                if (livro != null) {
                    return livro;
                }
                System.out.println("Livro nao encontrado.");
            }
        } catch (IllegalStateException | MongoException e) {
            System.out.println("Erro ao acessar o banco: " + mensagem(e));
            return null;
        }
    }

    // Regra de negocio (IllegalStateException) mostra a propria mensagem; erro do Mongo passa
    // pelo Conexao.descreverErro (ex.: "O MongoDB nao respondeu...").
    private String mensagem(RuntimeException e) {
        return e instanceof MongoException ? Conexao.descreverErro((MongoException) e) : e.getMessage();
    }
}
