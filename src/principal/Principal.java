package principal;

import reports.Relatorios;
import tela.Entrada;
import tela.TelaAluno;
import tela.TelaEmprestimo;
import tela.TelaEntidade;
import tela.TelaLivro;
import utils.Menu;
import utils.SplashScreen;

import java.util.Scanner;

public class Principal {
    private static Entrada entrada;
    private static TelaEntidade telaAluno;
    private static TelaEntidade telaLivro;
    private static TelaEntidade telaEmprestimo;
    private static Relatorios relatorios;

    public static void main(String[] args) {
        entrada = new Entrada(new Scanner(System.in));
        telaAluno = new TelaAluno(entrada);
        telaLivro = new TelaLivro(entrada);
        telaEmprestimo = new TelaEmprestimo(entrada);
        relatorios = new Relatorios();

        new SplashScreen().exibir();

        int opcao;
        do {
            Menu.exibir("MENU PRINCIPAL",
                    "1 - Relatorios",
                    "2 - Inserir documentos",
                    "3 - Remover documentos",
                    "4 - Atualizar documentos",
                    "0 - Sair");
            opcao = entrada.lerInteiro("Opcao");
            switch (opcao) {
                case 1:
                    menuRelatorios();
                    break;
                case 2:
                    menuEntidades("inserir");
                    break;
                case 3:
                    menuEntidades("remover");
                    break;
                case 4:
                    menuEntidades("atualizar");
                    break;
                case 0:
                    System.out.println("\nSaindo... ate logo!");
                    break;
                default:
                    System.out.println("Opcao invalida.");
            }
        } while (opcao != 0);
    }

    // Mostra as entidades e chama a tela da acao escolhida. Ao terminar, volta ao menu principal.
    private static void menuEntidades(String acao) {
        while (true) {
            Menu.exibir(acao.toUpperCase() + " DOCUMENTOS",
                    "1 - Alunos",
                    "2 - Livros",
                    "3 - Emprestimos",
                    "0 - Voltar");
            int opcao = entrada.lerInteiro("Opcao");

            switch (opcao) {
                case 1:
                    executar(telaAluno, acao);
                    return;
                case 2:
                    executar(telaLivro, acao);
                    return;
                case 3:
                    executar(telaEmprestimo, acao);
                    return;
                case 0:
                    return;
                default:
                    System.out.println("Opcao invalida.");
            }
        }
    }

    private static void executar(TelaEntidade tela, String acao) {
        if (acao.equals("inserir")) {
            tela.inserir();
        } else if (acao.equals("remover")) {
            tela.remover();
        } else {
            tela.atualizar();
        }
    }

    private static void menuRelatorios() {
        int opcao;
        do {
            Menu.exibir("RELATORIOS",
                    "1 - Total de emprestimos por aluno",
                    "2 - Total de emprestimos por livro",
                    "3 - Emprestimos com aluno e livro",
                    "4 - Emprestimos em atraso",
                    "0 - Voltar");
            opcao = entrada.lerInteiro("Opcao");

            switch (opcao) {
                case 1:
                    relatorios.emprestimosPorAluno();
                    break;
                case 2:
                    relatorios.emprestimosPorLivro();
                    break;
                case 3:
                    relatorios.emprestimosComAlunoELivro();
                    break;
                case 4:
                    relatorios.emprestimosEmAtraso();
                    break;
                case 0:
                    break;
                default:
                    System.out.println("Opcao invalida.");
            }
        } while (opcao != 0);
    }
}
