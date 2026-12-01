import java.io.*;
import java.util.*;

/** Interface de terminal para apresentar o bairro e executar as medições. */
public class Main {
    /** Faz os acentos aparecerem em qualquer terminal do Windows (PowerShell, cmd,
     * Git Bash, IntelliJ). Muda a página de código do console para UTF-8 (65001)
     * e passa a escrever em UTF-8. Sem console (saída redirecionada), o chcp
     * apenas falha em silêncio e a saída continua em UTF-8. */
    static void configurarAcentos() {
        if (System.getProperty("os.name", "").startsWith("Windows")) {
            try {
                new ProcessBuilder("cmd", "/c", "chcp 65001 > nul")
                        .redirectInput(ProcessBuilder.Redirect.INHERIT)
                        .redirectOutput(ProcessBuilder.Redirect.INHERIT)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start().waitFor();
            } catch (IOException | InterruptedException e) {
                // Sem cmd disponível: segue em UTF-8 mesmo assim.
            }
        }
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true,
                                      java.nio.charset.StandardCharsets.UTF_8));
    }

    /** Lê as escolhas com Scanner e exibe a rota como uma sequência de esquinas. */
    public static void main(String[] args) {
        configurarAcentos();
        try (Scanner entrada = new Scanner(System.in)) {
            while (true) {
                System.out.println("\n1 - Varrição de ruas   2 - Benchmark   0 - Sair");
                if (!entrada.hasNextLine()) return;
                switch (entrada.nextLine().trim()) {
                    case "0" -> { return; }
                    case "1" -> {
                        System.out.println("1 - Gulosa   2 - Enumeração exata");
                        if (!entrada.hasNextLine()) return;
                        String escolha = entrada.nextLine().trim();
                        if (!Set.of("1", "2").contains(escolha)) {
                            System.out.println("Estratégia inválida.");
                            continue;
                        }
                        var estrategia = escolha.equals("1") ? CarteiroChines.Estrategia.GULOSA
                                                             : CarteiroChines.Estrategia.EXATA;
                        var r = CarteiroChines.resolver(GeradorGrafos.bairro(), estrategia);
                        System.out.println("Varrição de um bairro simulado: cada número é uma esquina.");
                        System.out.println("Esquinas de grau ímpar: " + r.impares());
                        System.out.println("Travessias adicionais:");
                        for (Aresta a : r.repeticoes())
                            System.out.printf("  %d — %d | %s | %d m%n", a.origem(), a.destino(), a.nome(), a.peso());
                        System.out.println("Circuito: " + r.circuito());
                        System.out.printf("Original: %d m | Adicional: %d m | Total: %d m%n",
                                          r.original(), r.total()-r.original(), r.total());
                    }
                    case "2" -> {
                        try { Benchmark.executar(); }
                        catch (IOException e) { System.out.println("Erro no benchmark: " + e.getMessage()); }
                    }
                    default -> System.out.println("Opção inválida.");
                }
            }
        }
    }
}
