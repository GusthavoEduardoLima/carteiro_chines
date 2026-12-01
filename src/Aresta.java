/** Uma incidência de rua. Os dois sentidos compartilham o ID da aresta física.
 * Ruas paralelas, inclusive as cópias da eulerianização, recebem IDs distintos. */
public record Aresta(int origem, int destino, int peso, String nome, int id) {}
