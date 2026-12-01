import java.util.*;

/** Instâncias para a apresentação e para os testes de desempenho. */
public class GeradorGrafos {
    /** Simula a varrição de oito esquinas numeradas. Os nomes são de ruas de
     * Teresina, mas as ligações e distâncias em metros são ilustrativas. */
    public static Grafo bairro() {
        Grafo g = new Grafo(8);
        g.adicionar(0, 1, 80, "Rua Álvaro Mendes");
        g.adicionar(1, 2, 30, "Rua Coelho Rodrigues");
        g.adicionar(2, 3, 80, "Rua Paissandu");
        g.adicionar(3, 4, 120, "Rua Félix Pacheco");
        g.adicionar(4, 5, 100, "Rua Simplício Mendes");
        g.adicionar(5, 6, 90, "Rua Rui Barbosa");
        g.adicionar(6, 7, 110, "Rua David Caldas");
        g.adicionar(7, 0, 130, "Rua Desembargador Freitas");
        g.adicionar(0, 2, 200, "Rua Areolino de Abreu");
        g.adicionar(1, 3, 210, "Rua Eliseu Martins");
        return g;
    }

    /** Uma árvore aleatória garante conectividade. Acrescentamos atalhos;
     * se todos os graus ficarem pares, outra rua entre 0 e 1 torna ambos ímpares.
     * O peso da primeira aresta identifica a amostra (0 a 9) módulo 10,
     * garantindo grafos ponderados distintos dentro de cada lote. */
    public static Grafo aleatorio(int n, Random rng, int amostra) {
        if (n < 2) throw new IllegalArgumentException("São necessários dois vértices.");
        Grafo g = new Grafo(n);
        for (int v = 1; v < n; v++) {
            int peso = v == 1 ? 10 * rng.nextInt(100) + amostra + 1 : 1 + rng.nextInt(1000);
            g.adicionar(rng.nextInt(v), v, peso, "Rua " + v);
        }
        int extras = 1 + rng.nextInt(n);
        for (int i = 0; i < extras; i++) {
            int u = rng.nextInt(n);
            int v = rng.nextInt(n - 1);
            if (v >= u) v++;
            g.adicionar(u, v, 1 + rng.nextInt(1000), "Atalho " + i);
        }
        if (g.impares().isEmpty()) g.adicionar(0, 1, 1 + rng.nextInt(1000), "Travessa");
        return g;
    }

    /** Grafo aleatório não euleriano com exatamente k esquinas ímpares. Ligar dois
     * ímpares torna ambos pares; ligar dois pares torna ambos ímpares. Assim o
     * tamanho do 1-matching varia sem mudar o número de vértices. */
    public static Grafo comImpares(int n, int k, Random rng, int amostra) {
        if (k < 2 || k % 2 == 1 || k > n)
            throw new IllegalArgumentException("k deve ser par, entre 2 e o número de vértices.");
        Grafo g = aleatorio(n, rng, amostra);
        for (int ajuste = 0; ; ajuste++) {
            List<Integer> impares = g.impares();
            if (impares.size() == k) return g;
            List<Integer> fonte = impares.size() > k ? impares : new ArrayList<>();
            if (fonte.isEmpty())
                for (int v = 0; v < g.ordem(); v++) if (g.grau(v) % 2 == 0) fonte.add(v);
            Collections.shuffle(fonte, rng);
            g.adicionar(fonte.get(0), fonte.get(1), 1 + rng.nextInt(1000), "Ajuste " + ajuste);
        }
    }
}
