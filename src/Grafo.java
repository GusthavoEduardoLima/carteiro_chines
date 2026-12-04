import java.util.*;


public class Grafo {
    private final List<List<Aresta>> adj = new ArrayList<>();
    final List<Aresta> ruas = new ArrayList<>(); // Uma orientação por ID, para cópia e relatório.
    long custo;

    public Grafo(int n) {
        if (n < 1) throw new IllegalArgumentException("Informe ao menos um vértice.");
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
    }

    public int ordem() { return adj.size(); }

    public List<Aresta> vizinhas(int v) { return Collections.unmodifiableList(adj.get(v)); }

    public void adicionar(int u, int v, int peso, String nome) {
        Objects.checkIndex(u, ordem());
        Objects.checkIndex(v, ordem());
        if (peso < 0) throw new IllegalArgumentException("Dijkstra exige peso não negativo.");
        int id = ruas.size();
        Aresta ida = new Aresta(u, v, peso, nome, id);
        adj.get(u).add(ida);
        adj.get(v).add(new Aresta(v, u, peso, nome, id));
        ruas.add(ida);
        custo += peso;
    }

    public int grau(int v) { return adj.get(v).size(); }

    public List<Integer> impares() {
        List<Integer> lista = new ArrayList<>();
        for (int v = 0; v < ordem(); v++) if (grau(v) % 2 == 1) lista.add(v);
        return lista;
    }

    public boolean conexo() {
        Queue<Integer> fila = new ArrayDeque<>();
        boolean[] visto = new boolean[ordem()];
        fila.add(0);
        visto[0] = true;
        int contagem = 0;
        while (!fila.isEmpty()) {
            int u = fila.remove();
            contagem++;
            for (Aresta a : adj.get(u)) {
                if (!visto[a.destino()]) {
                    visto[a.destino()] = true;
                    fila.add(a.destino());
                }
            }
        }
        return contagem == ordem();
    }
}
