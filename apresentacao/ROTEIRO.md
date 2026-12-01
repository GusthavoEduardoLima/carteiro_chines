# Roteiro da apresentação — Problema do Carteiro Chinês

**Disciplina:** Teoria e Aplicações em Grafos — Prof. Dr. Antônio Costa
**Duração prevista:** cerca de 18 minutos, mais as perguntas
**Material:** o site da apresentação. Use as setas ou a barra de espaço para avançar, **N** para mostrar ou esconder estas notas na tela e **F** para tela cheia.

A divisão de falas é uma sugestão; troquem à vontade. Cada pessoa fala de um bloco seguido, para as trocas ficarem naturais.

| Bloco | Slides | Quem | Tempo |
|---|---|---|---|
| Abertura e problema | 1–3 | Francisco | 2 min 30 s |
| Teoria | 4–6 | Héric | 4 min |
| Estratégias, demonstração e código | 7–9 | Gusthavo | 5 min 30 s |
| Experimentos e resultados | 10–12 | Luis | 4 min |
| Qualidade, conclusão e perguntas | 13–15 | Francisco | 2 min + perguntas |

---

## 1. Capa — Francisco (30 s)
- Apresentar o grupo e o tema: tema (c), problema do carteiro chinês em grafos não orientados.
- Uma frase sobre o que vem: "vamos mostrar como achar a menor rota que passa por todas as ruas de um bairro e quanto isso custa computacionalmente".

## 2. O problema — Francisco (1 min)
- Situação: um caminhão varredor sai da garagem, precisa passar por **todas as ruas** e voltar. Qual o menor percurso?
- Foi proposto por Mei-Ko Kwan em 1962, um matemático chinês — daí o nome.
- Diferença para o caixeiro viajante: aqui o que importa são as **ruas** (arestas), não os pontos (vértices).
- Aplicações: coleta de lixo, varrição, correios, leitura de medidores.

## 3. Modelagem — Francisco (1 min)
- Esquina = vértice, rua = aresta, comprimento em metros = peso.
- As ruas são de mão dupla e o caminhão varre a rua inteira numa passagem, então o grafo é **não orientado**.
- O bairro tem 8 esquinas e 10 ruas, total de **1.150 m**. Os nomes são de ruas do centro de Teresina, mas as ligações e distâncias são ilustrativas.
- Passar para o Héric: "a pergunta é: dá para fazer isso sem repetir nenhuma rua?"

## 4. Euler — Héric (1 min 30 s)
- Teorema de Euler: um grafo conexo tem circuito que usa cada aresta exatamente uma vez **se e somente se todos os vértices têm grau par**.
- Intuição: toda vez que o caminhão entra numa esquina, precisa sair por outra rua; as ruas de cada esquina são usadas em pares.
- No bairro, as esquinas 0, 1, 2 e 3 têm grau 3 (ímpar), então algumas ruas **terão** de ser repetidas.
- Detalhe: o número de vértices ímpares é sempre par, porque a soma dos graus é 2m.

## 5. A ideia — Héric (1 min 30 s)
- Repetir todas as ruas de um caminho entre dois ímpares muda a paridade **só das pontas**; quem está no meio ganha +2.
- Então basta juntar os ímpares em pares e repetir o caminho mínimo de cada par.
- Escolher esses pares com custo mínimo é o **emparelhamento perfeito de custo mínimo**, o 1-matching do enunciado.
- Custo final = 1.150 m (obrigatório) + soma dos caminhos repetidos.

## 6. O método em 5 etapas — Héric (1 min)
- Percorrer as etapas: conexidade e ímpares → Dijkstra de cada ímpar → 1-matching → duplicar caminhos → Hierholzer.
- Citar as complexidades na tela; dizer que a etapa 3 é onde as duas estratégias diferem.
- Passar para o Gusthavo: "e é justamente nessa etapa 3 que comparamos duas estratégias".

## 7. Duas formas de emparelhar — Gusthavo (1 min 30 s)
- **Gulosa**: ordena todos os pares pela distância e vai pegando o mais barato cujos dois vértices estejam livres. Rápida, O(k² log k), mas sem garantia de ótimo.
- **Enumeração completa**: testa todos os emparelhamentos por backtracking, fixando sempre o primeiro vértice livre. Garante o ótimo.
- Mostrar a tabela: são (k−1)!! emparelhamentos. Com 16 ímpares já são 2 milhões; com 30, seis quatrilhões.

## 8. Demonstração — Gusthavo (2 min 30 s)
- Clicar em **Avançar** passo a passo com a **Gulosa**: ímpares → distâncias → ela pega 1–2 (30 m) primeiro e é obrigada a pegar 0–3 (190 m) → **220 m** repetidos, rota de **1.370 m**.
- Trocar para **Enumeração** e repetir: ela compara os três emparelhamentos e escolhe {0–1, 2–3} → **160 m** repetidos, rota de **1.310 m**.
- No último passo, deixar o caminhão percorrer o circuito.
- Mensagem: a escolha localmente mais barata da gulosa piorou o resultado global.

## 9. Implementação — Gusthavo (1 min 30 s)
- Java 17+, sem nenhuma biblioteca externa; compila só com `javac`.
- Lista de adjacência (memória O(n + m)); multigrafo, porque ruas repetidas viram arestas paralelas; cada rua tem um id compartilhado pelos dois sentidos.
- Ao final, o programa confere que o circuito fecha e usa todas as arestas.
- Passar para o Luis: "agora, quanto isso custa em tempo?"

## 10. Como medimos — Luis (1 min)
- Seguindo o enunciado: grafos não orientados **não eulerianos**, **10 instâncias por dimensão**, **média do tempo de CPU**.
- Tempo de CPU da thread, não de relógio. Como o relógio do Windows anda de 15,6 em 15,6 ms, repetimos cada lote até somar 0,5 s.
- Dois geradores: um varia o número de vértices (para a gulosa); o outro fixa 40 vértices e varia só o número de ímpares (para comparar com a enumeração).
- Sementes fixas: as instâncias são sempre as mesmas.

## 11. Gulosa em escala — Luis (1 min 30 s)
- De 10 a 2.000 vértices; com 2.000 vértices (cerca de 1.080 ímpares) leva **0,4 s**.
- Ao dobrar de 1.000 para 2.000 vértices o tempo multiplicou por **4,36**; a teoria O(n² log n) prevê **4,40**.
- Quem domina o tempo são os Dijkstra, não o emparelhamento.

## 12. Enumeração × gulosa — Luis (1 min 30 s)
- Escala logarítmica: a gulosa fica quase reta; a enumeração dispara a partir de k = 10.
- A cada 2 ímpares a mais, o tempo multiplica por um fator que se aproxima de k − 1 (5,8 → 10,2 → 16,5).
- Com k = 16: **56 ms contra 0,064 ms**, cerca de 880 vezes mais lenta.
- Extrapolando: k = 20 levaria ~18 s; k = 24, ~2,4 h; k = 30, cerca de 5 anos.
- Passar para o Francisco: "e o que a gulosa perde em qualidade?"

## 13. Qualidade — Francisco (1 min)
- Com k ≥ 4 a gulosa acertou o ótimo em **22 de 70** instâncias (31%).
- Em média, repetiu **8,3%** mais distância que o ótimo (de 3% a 14%, conforme k).
- Lembrar que é só sobre o trecho repetido: a rota total piora proporcionalmente menos.

## 14. Conclusões — Francisco (1 min)
- Enumeração: ótima, mas só viável com poucos ímpares.
- Gulosa: escala para malhas reais, com rotas um pouco mais longas.
- Trabalhos futuros: algoritmo de Edmonds (ótimo em tempo polinomial), busca local sobre o emparelhamento guloso, mapas reais, ruas de mão única.

## 15. Perguntas — todos
- Agradecer e abrir para perguntas.

### Perguntas prováveis e respostas curtas
- **Por que não usar o algoritmo de Edmonds?** O enunciado pedia heurística ou enumeração; Edmonds fica como trabalho futuro.
- **Por que tempo de CPU e não de relógio?** O enunciado pede tempo de CPU, e ele não conta o tempo em que o processo está esperando o sistema operacional.
- **E se o grafo for desconexo?** Não existe solução com um único caminhão; o programa recusa a entrada.
- **Por que a gulosa às vezes acerta?** Quando os pares mais baratos não competem pelos mesmos vértices, a escolha gulosa coincide com a ótima.
- **Por que limitar a enumeração a 16 ímpares?** Com 18 já seriam 34 milhões de emparelhamentos (cerca de 1 s por instância); com 20, 654 milhões.
