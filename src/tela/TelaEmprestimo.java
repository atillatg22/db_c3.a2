package tela;

import controller.ControllerEmprestimo;
import model.Aluno;
import model.Emprestimo;
import model.Livro;

import java.sql.SQLException;
import java.util.List;

public class TelaEmprestimo implements TelaEntidade {
    private final ControllerEmprestimo controller = new ControllerEmprestimo();
    private final TelaAluno telaAluno;
    private final TelaLivro telaLivro;
    private final Entrada entrada;

    public TelaEmprestimo(Entrada entrada) {
        this.entrada = entrada;
        this.telaAluno = new TelaAluno(entrada);
        this.telaLivro = new TelaLivro(entrada);
    }

    public void inserir() {
        do {
            System.out.println("\n=== INSERIR EMPRESTIMO ===");
            Aluno aluno = telaAluno.escolher();
            if (aluno == null) {
                break;
            }
            Livro livro = telaLivro.escolher();
            if (livro == null) {
                break;
            }

            Emprestimo emprestimo = new Emprestimo();
            emprestimo.setAluno(aluno);
            emprestimo.setLivro(livro);
            emprestimo.setDataEmprestimo(entrada.lerData("Data do emprestimo"));
            emprestimo.setDataPrevistaDevolucao(entrada.lerData("Data prevista de devolucao"));
            emprestimo.setDataDevolucao(null);

            try {
                controller.inserir(emprestimo);
                System.out.println("Emprestimo inserido: " + emprestimo);
            } catch (IllegalStateException | SQLException e) {
                System.out.println("Nao foi possivel inserir: " + e.getMessage());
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
                Aluno aluno = telaAluno.escolher();
                if (aluno != null) {
                    emprestimo.setAluno(aluno);
                }
            }
            if (entrada.confirmar("Alterar o livro (atual: " + emprestimo.getLivro().getTitulo() + ")?")) {
                Livro livro = telaLivro.escolher();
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
                Emprestimo atualizado = controller.atualizar(emprestimo);
                System.out.println("Emprestimo atualizado: " + atualizado);
            } catch (IllegalStateException | SQLException e) {
                System.out.println("Nao foi possivel atualizar: " + e.getMessage());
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

            if (!entrada.confirmar("Remover o emprestimo " + emprestimo.getIdEmprestimo() + "?")) {
                break;
            }

            try {
                controller.remover(emprestimo.getIdEmprestimo());
                System.out.println("Emprestimo removido.");
            } catch (IllegalStateException | SQLException e) {
                System.out.println("Nao foi possivel remover: " + e.getMessage());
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
        } catch (SQLException e) {
            System.out.println("Erro ao acessar o banco: " + e.getMessage());
            return null;
        }
    }
}
