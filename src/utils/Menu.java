package utils;

// Monta os menus do console no mesmo formato.
public class Menu {
    public static final int LARGURA = 44;

    public static void exibir(String titulo, String... opcoes) {
        System.out.println("\n" + "=".repeat(LARGURA));
        System.out.println(titulo);
        System.out.println("=".repeat(LARGURA));
        for (String opcao : opcoes) {
            System.out.println(opcao);
        }
    }
}
