package tela;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Scanner;

// Leitura de dados no console, compartilhada pelas telas.
public class Entrada {
    // STRICT recusa datas como 31/02 em vez de ajustar para o ultimo dia do mes.
    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final Scanner scanner;

    public Entrada(Scanner scanner) {
        this.scanner = scanner;
    }

    // Encerra o programa se a entrada acabar (Ctrl+D).
    private String lerLinha() {
        if (!scanner.hasNextLine()) {
            System.out.println("\nEntrada encerrada. Saindo...");
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }

    // Se obrigatorio, repete ate o usuario digitar algo.
    public String lerTexto(String rotulo, boolean obrigatorio, int tamanhoMaximo) {
        while (true) {
            System.out.print(rotulo + ": ");
            String valor = lerLinha();
            if (valor.isEmpty() && obrigatorio) {
                System.out.println("Campo obrigatorio.");
            } else if (valor.length() > tamanhoMaximo) {
                System.out.println("Use no maximo " + tamanhoMaximo + " caracteres.");
            } else {
                return valor;
            }
        }
    }

    public int lerInteiro(String rotulo) {
        while (true) {
            System.out.print(rotulo + ": ");
            try {
                return Integer.parseInt(lerLinha());
            } catch (NumberFormatException e) {
                System.out.println("Digite um numero inteiro.");
            }
        }
    }

    // Devolve null se o usuario so apertar Enter.
    public Integer lerInteiroOpcional(String rotulo) {
        while (true) {
            System.out.print(rotulo + " (Enter para deixar vazio): ");
            String valor = lerLinha();
            if (valor.isEmpty()) {
                return null;
            }
            try {
                return Integer.parseInt(valor);
            } catch (NumberFormatException e) {
                System.out.println("Digite um numero inteiro.");
            }
        }
    }

    public boolean confirmar(String pergunta) {
        while (true) {
            System.out.print(pergunta + " (s/n): ");
            String resposta = lerLinha().toLowerCase();
            if (resposta.equals("s") || resposta.equals("sim")) {
                return true;
            }
            if (resposta.equals("n") || resposta.equals("nao")) {
                return false;
            }
            System.out.println("Responda s ou n.");
        }
    }

    // Mostra o valor atual e mantem ele se o usuario so apertar Enter.
    public String editarTexto(String rotulo, String atual, int tamanhoMaximo) {
        while (true) {
            System.out.print(rotulo + " [" + (atual == null ? "" : atual) + "]: ");
            String valor = lerLinha();
            if (valor.isEmpty()) {
                return atual;
            }
            if (valor.length() <= tamanhoMaximo) {
                return valor;
            }
            System.out.println("Use no maximo " + tamanhoMaximo + " caracteres.");
        }
    }

    // Igual ao editarTexto, mas permite apagar o valor digitando "-".
    public String editarTextoOpcional(String rotulo, String atual, int tamanhoMaximo) {
        String valor = editarTexto(rotulo + " (- para apagar)", atual, tamanhoMaximo);
        return "-".equals(valor) ? null : valor;
    }

    // Repete ate o usuario digitar uma data valida no formato dd/mm/aaaa.
    public LocalDate lerData(String rotulo) {
        while (true) {
            System.out.print(rotulo + " (dd/mm/aaaa): ");
            String valor = lerLinha();
            try {
                return LocalDate.parse(valor, FORMATO_DATA);
            } catch (DateTimeParseException e) {
                System.out.println("Data invalida. Use o formato dd/mm/aaaa.");
            }
        }
    }

    // Igual ao lerData, mas devolve null se o usuario so apertar Enter.
    public LocalDate lerDataOpcional(String rotulo) {
        while (true) {
            System.out.print(rotulo + " (dd/mm/aaaa, Enter para deixar vazio): ");
            String valor = lerLinha();
            if (valor.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(valor, FORMATO_DATA);
            } catch (DateTimeParseException e) {
                System.out.println("Data invalida. Use o formato dd/mm/aaaa.");
            }
        }
    }

    // Mostra o valor atual e mantem ele se o usuario so apertar Enter.
    public LocalDate editarData(String rotulo, LocalDate atual) {
        while (true) {
            System.out.print(rotulo + " (dd/mm/aaaa) [" + formatar(atual) + "]: ");
            String valor = lerLinha();
            if (valor.isEmpty()) {
                return atual;
            }
            try {
                return LocalDate.parse(valor, FORMATO_DATA);
            } catch (DateTimeParseException e) {
                System.out.println("Data invalida. Use o formato dd/mm/aaaa.");
            }
        }
    }

    public String formatar(LocalDate data) {
        return data == null ? "" : data.format(FORMATO_DATA);
    }
}
