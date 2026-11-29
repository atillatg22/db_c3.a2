package tela;

import com.mongodb.MongoException;
import conexion.Conexao;
import controller.ControllerAluno;
import model.Aluno;

import java.util.List;

public class TelaAluno implements TelaEntidade {
    private final ControllerAluno controller = new ControllerAluno();
    private final Entrada entrada;

    public TelaAluno(Entrada entrada) {
        this.entrada = entrada;
    }

    public void inserir() {
        do {
            System.out.println("\n=== INSERIR ALUNO ===");
            Aluno aluno = new Aluno();
            aluno.setNome(entrada.lerTexto("Nome", true, 100));
            aluno.setMatricula(entrada.lerTexto("Matricula", true, 20));
            aluno.setTurma(entrada.lerTexto("Turma", true, 20));
            aluno.setEmail(entrada.lerTexto("E-mail (opcional)", false, 100));

            try {
                Aluno inserido = controller.inserir(aluno);
                System.out.println("Aluno inserido: " + inserido);
            } catch (IllegalStateException | MongoException e) {
                System.out.println("Nao foi possivel inserir: " + mensagem(e));
            }
        } while (entrada.confirmar("Deseja inserir mais algum aluno?"));
    }

    public void atualizar() {
        do {
            System.out.println("\n=== ATUALIZAR ALUNO ===");
            Aluno aluno = escolher();
            if (aluno == null) {
                break;
            }

            System.out.println("Aperte Enter para manter o valor atual.");
            aluno.setNome(entrada.editarTexto("Nome", aluno.getNome(), 100));
            aluno.setMatricula(entrada.editarTexto("Matricula", aluno.getMatricula(), 20));
            aluno.setTurma(entrada.editarTexto("Turma", aluno.getTurma(), 20));
            aluno.setEmail(entrada.editarTextoOpcional("E-mail", aluno.getEmail(), 100));

            try {
                Aluno atualizado = controller.atualizar(aluno);
                System.out.println("Aluno atualizado: " + atualizado);
            } catch (IllegalStateException | MongoException e) {
                System.out.println("Nao foi possivel atualizar: " + mensagem(e));
            }
        } while (entrada.confirmar("Deseja atualizar mais algum aluno?"));
    }

    public void remover() {
        do {
            System.out.println("\n=== REMOVER ALUNO ===");
            Aluno aluno = escolher();
            if (aluno == null) {
                break;
            }

            if (!entrada.confirmar("Remover " + aluno.getNome() + "?")) {
                break;
            }

            try {
                int emprestimos = controller.contarEmprestimos(aluno.getIdAluno());
                boolean apagarEmprestimos = false;
                if (emprestimos > 0) {
                    System.out.println("Esse aluno tem " + emprestimos + " emprestimo(s) registrado(s).");
                    apagarEmprestimos = entrada.confirmar("Remover tambem esses emprestimos?");
                    if (!apagarEmprestimos) {
                        System.out.println("Aluno nao removido.");
                        continue;
                    }
                }
                controller.remover(aluno.getIdAluno(), apagarEmprestimos);
                System.out.println("Aluno removido.");
            } catch (IllegalStateException | MongoException e) {
                System.out.println("Nao foi possivel remover: " + mensagem(e));
            }
        } while (entrada.confirmar("Deseja remover mais algum aluno?"));
    }

    // Lista os alunos e devolve o escolhido, ou null se nao houver ou o usuario voltar.
    public Aluno escolher() {
        try {
            List<Aluno> alunos = controller.listar();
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
                Aluno aluno = controller.buscar(id);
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

    // Regra de negocio (IllegalStateException) mostra a propria mensagem; erro do Mongo passa
    // pelo Conexao.descreverErro (ex.: "O MongoDB nao respondeu...").
    private String mensagem(RuntimeException e) {
        return e instanceof MongoException ? Conexao.descreverErro((MongoException) e) : e.getMessage();
    }
}
