import java.io.*;
import java.util.*;

/** Compara dimensões mantendo fixos o gerador e a estratégia de emparelhamento. */
public class Benchmark {
    /** Aquece a JVM e mede dez soluções completas por dimensão. nanoTime mede
     * tempo decorrido, que pode incluir pausas da JVM e do escalonador. */
    public static void executar() throws IOException {
        Random aquecimento = new Random(17);
        for (int i = 0; i < 30; i++)
            CarteiroChines.resolver(GeradorGrafos.aleatorio(50, aquecimento, i % 10),
                                    CarteiroChines.Estrategia.GULOSA);
        Random rng = new Random(2026); // Reproduz as instâncias entre execuções.
        System.out.println("Benchmark guloso — tempo decorrido, média de 10 instâncias");
        System.out.printf("%12s %18s %18s %18s%n", "Vértices (V)", "Arestas Médias (E)",
                          "Ímpares Médios", "Tempo Médio (ms)");
        try (PrintWriter csv = new PrintWriter(new FileWriter("resultados_benchmark.csv"))) {
            csv.println("vertices,arestas_medias,impares_medios,tempo_medio_ms");
            for (int n : new int[]{10, 20, 30, 50, 100, 200}) {
                int arestas = 0, impares = 0;
                long nanos = 0;
                for (int i = 0; i < 10; i++) {
                    Grafo g = GeradorGrafos.aleatorio(n, rng, i);
                    long inicio = System.nanoTime();
                    var resultado = CarteiroChines.resolver(g, CarteiroChines.Estrategia.GULOSA);
                    nanos += System.nanoTime() - inicio;
                    arestas += g.ruas.size();
                    impares += resultado.impares().size();
                }
                double ms = nanos / 10.0 / 1_000_000;
                System.out.printf("%12d %18.1f %18.1f %18.6f%n", n, arestas/10.0, impares/10.0, ms);
                csv.printf(Locale.ROOT, "%d,%.1f,%.1f,%.6f%n", n, arestas/10.0, impares/10.0, ms);
            }
            if (csv.checkError()) throw new IOException("Falha ao gravar o CSV.");
        }
        System.out.println("Arquivo gerado: resultados_benchmark.csv");
    }
}
