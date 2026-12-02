import java.io.*;
import java.lang.management.*;
import java.nio.file.*;
import java.util.*;

/** Mede o esforço computacional em tempo de CPU e compara a heurística gulosa
 * com a enumeração completa do 1-matching. Cada dimensão usa 10 instâncias. */
public class Benchmark {
    static final int INSTANCIAS = 10;
    /** A comparação de qualidade é barata, então usa mais grafos para médias mais estáveis. */
    static final int INSTANCIAS_QUALIDADE = 100;
    static final int[] VERTICES = {10, 20, 50, 100, 200, 500, 1000, 2000};
    static final int[] IMPARES = {2, 4, 6, 8, 10, 12, 14, 16};
    static final int VERTICES_EXATA = 40;
    /** O relógio de CPU por thread do Windows avança em saltos de cerca de 15,6 ms.
     * Repetimos o lote até acumular meio segundo, o que limita o erro a ~3%. */
    static final long LOTE_MINIMO_NS = 500_000_000L;
    static final Path PASTA = Path.of("resultados");
    static final ThreadMXBean MX = ManagementFactory.getThreadMXBean();
    static long sumidouro; // Usa os resultados para a JIT não descartar o cálculo.

    record LinhaGulosa(int vertices, double arestas, double impares, double ms) {}
    record LinhaExata(int impares, double arestas, double msExata, double msGulosa,
                      double adicionalExata, double adicionalGulosa,
                      double diferencaPct, int vezesOtima) {}

    /** Tempo de CPU da thread atual; recorre ao tempo decorrido se a JVM não o oferecer. */
    static long agora() {
        return MX.isCurrentThreadCpuTimeSupported() ? MX.getCurrentThreadCpuTime() : System.nanoTime();
    }

    /** Resolve as 10 instâncias do lote, dobrando as repetições até o tempo
     * acumulado ser mensurável. Devolve a média aritmética por instância, em ms. */
    static double cpuMedioMs(List<Grafo> lote, CarteiroChines.Estrategia estrategia) {
        for (int rep = 1; ; rep *= 2) {
            long inicio = agora();
            for (int r = 0; r < rep; r++)
                for (Grafo g : lote) sumidouro += CarteiroChines.resolver(g, estrategia).total();
            long decorrido = agora() - inicio;
            if (decorrido >= LOTE_MINIMO_NS || rep >= 1 << 20)
                return decorrido / (double) rep / lote.size() / 1e6;
        }
    }

    public static void executar() throws IOException {
        if (MX.isCurrentThreadCpuTimeSupported()) {
            if (!MX.isThreadCpuTimeEnabled()) MX.setThreadCpuTimeEnabled(true);
        } else {
            System.out.println("Aviso: tempo de CPU indisponível nesta JVM; usando tempo decorrido.");
        }
        Files.createDirectories(PASTA);
        aquecer();
        List<LinhaGulosa> gulosa = medirGulosa();
        List<LinhaExata> exata = medirExata();
        graficos(gulosa, exata);
        System.out.println("\nArquivos gerados em " + PASTA.toAbsolutePath() + ":");
        System.out.println("  gulosa.csv, exata_vs_gulosa.csv, grafico_tempo_gulosa.png,");
        System.out.println("  grafico_tempo_exata_vs_gulosa.png, grafico_qualidade.png");
    }

    /** Executa as duas estratégias antes de medir, para que a JIT já tenha compilado o código. */
    static void aquecer() {
        Random rng = new Random(17);
        for (int i = 0; i < 30; i++) {
            CarteiroChines.resolver(GeradorGrafos.aleatorio(100, rng, i % 10), CarteiroChines.Estrategia.GULOSA);
            CarteiroChines.resolver(GeradorGrafos.comImpares(30, 10, rng, i % 10), CarteiroChines.Estrategia.EXATA);
        }
    }

    /** Heurística gulosa em grafos não eulerianos de dimensão crescente. */
    static List<LinhaGulosa> medirGulosa() throws IOException {
        Random rng = new Random(2026); // Reproduz as instâncias entre execuções.
        List<LinhaGulosa> linhas = new ArrayList<>();
        System.out.println("\nHeurística gulosa — tempo médio de CPU de 10 instâncias por dimensão");
        System.out.printf("%12s %18s %16s %20s%n", "Vértices (V)", "Arestas médias", "Ímpares médios",
                          "CPU médio (ms)");
        try (PrintWriter csv = new PrintWriter(Files.newBufferedWriter(PASTA.resolve("gulosa.csv")))) {
            csv.println("vertices,arestas_medias,impares_medios,tempo_cpu_medio_ms");
            for (int n : VERTICES) {
                List<Grafo> lote = new ArrayList<>();
                int arestas = 0, impares = 0;
                for (int i = 0; i < INSTANCIAS; i++) {
                    Grafo g = GeradorGrafos.aleatorio(n, rng, i);
                    lote.add(g);
                    arestas += g.ruas.size();
                    impares += g.impares().size();
                }
                var l = new LinhaGulosa(n, arestas / (double) INSTANCIAS, impares / (double) INSTANCIAS,
                                        cpuMedioMs(lote, CarteiroChines.Estrategia.GULOSA));
                linhas.add(l);
                System.out.printf("%12d %18.1f %16.1f %20.6f%n", l.vertices(), l.arestas(), l.impares(), l.ms());
                csv.printf(Locale.ROOT, "%d,%.1f,%.1f,%.6f%n", l.vertices(), l.arestas(), l.impares(), l.ms());
            }
            if (csv.checkError()) throw new IOException("Falha ao gravar gulosa.csv.");
        }
        return linhas;
    }

    /** Fixa o número de vértices e varia só a quantidade de ímpares (k), que é o que
     * determina o tamanho do 1-matching: a enumeração testa (k-1)·(k-3)·…·1 emparelhamentos.
     * O tempo usa as 10 instâncias exigidas; a qualidade (distância da gulosa até o ótimo)
     * usa 100 instâncias por k — as mesmas 10 do tempo mais 90 de um gerador separado,
     * para que as instâncias cronometradas não mudem. */
    static List<LinhaExata> medirExata() throws IOException {
        Random rng = new Random(7), rngQualidade = new Random(77);
        List<LinhaExata> linhas = new ArrayList<>();
        System.out.printf("%nEnumeração exata × gulosa — %d vértices; tempo com %d instâncias e qualidade com %d por valor de k%n",
                          VERTICES_EXATA, INSTANCIAS, INSTANCIAS_QUALIDADE);
        System.out.printf("%4s %14s %16s %16s %14s %14s %12s %10s%n", "k", "Emparelham.", "CPU exata (ms)",
                          "CPU gulosa (ms)", "Adic. exata", "Adic. gulosa", "Diferença", "Gul.=ótima");
        try (PrintWriter csv = new PrintWriter(Files.newBufferedWriter(PASTA.resolve("exata_vs_gulosa.csv")))) {
            csv.println("impares,vertices,arestas_medias,emparelhamentos,tempo_cpu_exata_ms,tempo_cpu_gulosa_ms,"
                        + "adicional_medio_exata_m,adicional_medio_gulosa_m,diferenca_media_pct,vezes_gulosa_otima,"
                        + "instancias_qualidade");
            for (int k : IMPARES) {
                List<Grafo> lote = new ArrayList<>();
                int arestas = 0, vezesOtima = 0;
                long somaExata = 0, somaGulosa = 0;
                double somaPct = 0;
                for (int i = 0; i < INSTANCIAS_QUALIDADE; i++) {
                    Grafo g = i < INSTANCIAS ? GeradorGrafos.comImpares(VERTICES_EXATA, k, rng, i)
                                             : GeradorGrafos.comImpares(VERTICES_EXATA, k, rngQualidade, i % 10);
                    if (i < INSTANCIAS) {
                        lote.add(g);
                        arestas += g.ruas.size();
                    }
                    var e = CarteiroChines.resolver(g, CarteiroChines.Estrategia.EXATA);
                    var h = CarteiroChines.resolver(g, CarteiroChines.Estrategia.GULOSA);
                    long adE = e.total() - e.original(), adG = h.total() - h.original();
                    somaExata += adE;
                    somaGulosa += adG;
                    somaPct += 100.0 * (adG - adE) / adE;
                    if (adG == adE) vezesOtima++;
                }
                var l = new LinhaExata(k, arestas / (double) INSTANCIAS,
                        cpuMedioMs(lote, CarteiroChines.Estrategia.EXATA),
                        cpuMedioMs(lote, CarteiroChines.Estrategia.GULOSA),
                        somaExata / (double) INSTANCIAS_QUALIDADE, somaGulosa / (double) INSTANCIAS_QUALIDADE,
                        somaPct / INSTANCIAS_QUALIDADE, vezesOtima);
                linhas.add(l);
                long emparelhamentos = emparelhamentos(k);
                System.out.printf("%4d %14d %16.6f %16.6f %14.1f %14.1f %11.2f%% %6d/%d%n", k, emparelhamentos,
                                  l.msExata(), l.msGulosa(), l.adicionalExata(), l.adicionalGulosa(),
                                  l.diferencaPct(), l.vezesOtima(), INSTANCIAS_QUALIDADE);
                csv.printf(Locale.ROOT, "%d,%d,%.1f,%d,%.6f,%.6f,%.1f,%.1f,%.2f,%d,%d%n", k, VERTICES_EXATA,
                           l.arestas(), emparelhamentos, l.msExata(), l.msGulosa(), l.adicionalExata(),
                           l.adicionalGulosa(), l.diferencaPct(), l.vezesOtima(), INSTANCIAS_QUALIDADE);
            }
            if (csv.checkError()) throw new IOException("Falha ao gravar exata_vs_gulosa.csv.");
        }
        return linhas;
    }

    /** Número de emparelhamentos perfeitos de k vértices: (k-1)!! */
    static long emparelhamentos(int k) {
        long total = 1;
        for (int i = k - 1; i > 1; i -= 2) total *= i;
        return total;
    }

    static void graficos(List<LinhaGulosa> gulosa, List<LinhaExata> exata) throws IOException {
        double[] v = gulosa.stream().mapToDouble(LinhaGulosa::vertices).toArray();
        double[] k = exata.stream().mapToDouble(LinhaExata::impares).toArray();
        Grafico.linhas(PASTA.resolve("grafico_tempo_gulosa.png"),
                "Heurística gulosa: tempo médio de CPU (10 instâncias)",
                "Número de vértices (V)", "Tempo médio de CPU (ms)",
                List.of(new Grafico.Serie("Gulosa", v,
                        gulosa.stream().mapToDouble(LinhaGulosa::ms).toArray(), Grafico.AZUL)), false);
        Grafico.linhas(PASTA.resolve("grafico_tempo_exata_vs_gulosa.png"),
                "Tempo médio de CPU por número de ímpares (" + VERTICES_EXATA + " vértices)",
                "Vértices de grau ímpar (k)", "Tempo médio de CPU (ms, escala log)",
                List.of(new Grafico.Serie("Enumeração exata", k,
                                exata.stream().mapToDouble(LinhaExata::msExata).toArray(), Grafico.LARANJA),
                        new Grafico.Serie("Gulosa", k,
                                exata.stream().mapToDouble(LinhaExata::msGulosa).toArray(), Grafico.AZUL)),
                true);
        Grafico.linhas(PASTA.resolve("grafico_qualidade.png"),
                "Custo adicional médio: gulosa × ótimo (" + VERTICES_EXATA + " vértices)",
                "Vértices de grau ímpar (k)", "Distância repetida média (m)",
                List.of(new Grafico.Serie("Enumeração exata (ótimo)", k,
                                exata.stream().mapToDouble(LinhaExata::adicionalExata).toArray(), Grafico.LARANJA),
                        new Grafico.Serie("Gulosa", k,
                                exata.stream().mapToDouble(LinhaExata::adicionalGulosa).toArray(), Grafico.AZUL)),
                false);
    }
}
