import java.io.*;
import java.util.*;

/** Interface de terminal para apresentar o bairro e executar as medições. */
public class Main {
    /** Lê as escolhas com Scanner e exibe a rota como uma sequência de esquinas. */
    public static void main(String[] args) {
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
