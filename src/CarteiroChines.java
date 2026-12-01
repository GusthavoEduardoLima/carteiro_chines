import java.util.*;

/** Resolve o CPP fechado: o custo original é obrigatório. A escolha que altera
 * o custo final é quais caminhos repetir para corrigir os graus ímpares. */
public class CarteiroChines {
    public enum Estrategia { GULOSA, EXATA }
    /** Com 16 ímpares já são 15·13·…·1 ≈ 2 milhões de emparelhamentos; 18 passaria de 34 milhões. */
    public static final int MAX_IMPARES_EXATA = 16;
    /** i e j são índices na lista de ímpares, e não números de esquinas. */
    record Par(int i, int j, long custo) {}
    record Entrada(int vertice, long distancia) {}
    /** Cada predecessor guarda a aresta exata, inclusive quando há ruas paralelas. */
    record Arvore(long[] distancia, Aresta[] anterior) {}
    public record Resultado(List<Integer> impares, List<Aresta> repeticoes,
                            List<Integer> circuito, long original, long total) {}

    /** Calcula todos os caminhos mínimos a partir de um ímpar. Na fila podem
     * coexistir estimativas antigas: só a estimativa atual deve ser expandida. */
    static Arvore dijkstra(Grafo g, int origem) {
        long[] d = new long[g.ordem()];
        Arrays.fill(d, Long.MAX_VALUE);
        Aresta[] anterior = new Aresta[g.ordem()];
        PriorityQueue<Entrada> fila = new PriorityQueue<>(Comparator.comparingLong(Entrada::distancia));
        d[origem] = 0;
        fila.add(new Entrada(origem, 0));
        while (!fila.isEmpty()) {
            Entrada atual = fila.remove();
            int u = atual.vertice();
            if (atual.distancia() != d[u]) continue;
            for (Aresta a : g.vizinhas(u)) {
                long nova = d[u] + a.peso();
                int v = a.destino();
                if (nova < d[v]) {
                    anterior[v] = a;
                    d[v] = nova;
                    fila.add(new Entrada(v, nova));
                }
            }
        }
        return new Arvore(d, anterior);
    }

    /** Reconstrói qualquer caminho entre ímpares seguindo a árvore de trás para
     * frente. Materializamos só os escolhidos para evitar guardar caminhos redundantes. */
    static List<Aresta> caminho(Arvore arvore, int destino) {
        List<Aresta> ruas = new ArrayList<>();
        Aresta a = arvore.anterior()[destino];
        while (a != null) {
            ruas.add(a);
            a = arvore.anterior()[a.origem()];
        }
        Collections.reverse(ruas);
        return ruas;
    }

    /** Escolhe primeiro os pares mais baratos ainda disponíveis. Cada ímpar é
     * usado uma vez, mas uma escolha local pode deixar um par final caro. */
    static List<Par> guloso(long[][] custos) {
        int k = custos.length;
        List<Par> candidatos = new ArrayList<>();
        for (int i = 0; i < k; i++)
            for (int j = i + 1; j < k; j++)
                candidatos.add(new Par(i, j, custos[i][j]));
        Collections.sort(candidatos, Comparator.comparingLong(Par::custo));
        boolean[] usado = new boolean[k];
        List<Par> pares = new ArrayList<>();
        for (Par p : candidatos) {
            if (usado[p.i()] || usado[p.j()]) continue;
            usado[p.i()] = usado[p.j()] = true;
            pares.add(p);
        }
        return pares;
    }

    /** Enumera todos os parceiros do primeiro ímpar livre. Fixar esse primeiro
     * vértice evita repetir o mesmo emparelhamento em ordens diferentes.
     * Ao voltar da recursão, desfazemos a escolha para explorar o próximo ramo. */
    static void enumerar(long[][] custos, boolean[] usado, List<Par> parcial,
                         long soma, List<Par> melhor, long[] minimo) {
        int i = 0;
        while (i < usado.length && usado[i]) i++;
        if (i == usado.length) {
            if (soma < minimo[0]) {
                minimo[0] = soma;
                melhor.clear();
                melhor.addAll(parcial);
            }
            return;
        }
        usado[i] = true;
        for (int j = i + 1; j < usado.length; j++) {
            if (usado[j]) continue;
            usado[j] = true;
            parcial.add(new Par(i, j, custos[i][j]));
            enumerar(custos, usado, parcial, soma + custos[i][j], melhor, minimo);
            parcial.remove(parcial.size() - 1);
            usado[j] = false;
        }
        usado[i] = false;
    }

    /** Hierholzer consome uma rua por ID. O cursor de cada esquina só avança.
     * Uma esquina entra no resultado ao esgotar suas saídas; inverter a ordem
     * dessas retiradas encaixa os ciclos parciais no circuito final. */
    static List<Integer> hierholzer(Grafo g) {
        int[] cursor = new int[g.ordem()];
        boolean[] usada = new boolean[g.ruas.size()];
        ArrayDeque<Integer> pilha = new ArrayDeque<>();
        List<Integer> rota = new ArrayList<>();
        pilha.push(0);
        while (!pilha.isEmpty()) {
            int u = pilha.peek();
            if (cursor[u] == g.grau(u)) {
                rota.add(pilha.pop());
                continue;
            }
            Aresta a = g.vizinhas(u).get(cursor[u]++);
            if (!usada[a.id()]) {
                usada[a.id()] = true; // Marca os dois sentidos, sem afetar outra rua paralela.
                pilha.push(a.destino());
            }
        }
        Collections.reverse(rota);
        if (rota.size() - 1 != g.ruas.size() || !rota.get(0).equals(rota.get(rota.size()-1)))
            throw new IllegalStateException("Circuito incompleto.");
        return rota;
    }

    /** Coordena as etapas e duplica em uma cópia do grafo. Cada caminho altera
     * a paridade só nas pontas: nas esquinas internas acrescenta duas incidências. */
    public static Resultado resolver(Grafo g, Estrategia estrategia) {
        if (!g.conexo()) throw new IllegalArgumentException("O grafo precisa ser conexo.");
        List<Integer> impares = g.impares();
        int k = impares.size();
        if (estrategia == Estrategia.EXATA && k > MAX_IMPARES_EXATA)
            throw new IllegalArgumentException("A enumeração aceita até " + MAX_IMPARES_EXATA + " ímpares.");
        Arvore[] arvores = new Arvore[k];
        long[][] custos = new long[k][k];
        for (int i = 0; i < k; i++) {
            arvores[i] = dijkstra(g, impares.get(i));
            for (int j = 0; j < k; j++) custos[i][j] = arvores[i].distancia()[impares.get(j)];
        }
        List<Par> pares;
        if (estrategia == Estrategia.GULOSA) {
            pares = guloso(custos);
        } else {
            pares = new ArrayList<>();
            enumerar(custos, new boolean[k], new ArrayList<>(), 0, pares, new long[]{Long.MAX_VALUE});
        }
        Grafo ampliado = new Grafo(g.ordem());
        for (Aresta a : g.ruas) ampliado.adicionar(a.origem(), a.destino(), a.peso(), a.nome());
        List<Aresta> repeticoes = new ArrayList<>();
        for (Par p : pares) {
            for (Aresta a : caminho(arvores[p.i()], impares.get(p.j()))) {
                ampliado.adicionar(a.origem(), a.destino(), a.peso(), a.nome());
                repeticoes.add(a);
            }
        }
        return new Resultado(impares, repeticoes, hierholzer(ampliado), g.custo, ampliado.custo);
    }
}
