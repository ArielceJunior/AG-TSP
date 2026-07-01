import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

public class AGtsp {

    ArrayList<Cidade> cidades = new ArrayList<>();

    private int tamPopulacao;
    private int tamCromossomo = 0;
    private int probMutacao;      // percentual (0-100) de chance de mutação por filho gerado
    private int qtdeCruzamentos;  // quantidade de pares de cruzamento por geração
    private int numeroGeracoes;

    private ArrayList<ArrayList<Cidade>> populacao = new ArrayList<>();
    private ArrayList<Integer> roletaVirtual = new ArrayList<>();

    private Random rand = new Random();

    public AGtsp(int tamPopulacao, int probMutacao, int qtdeCruzamentos, int numeroGeracoes) {
        this.tamPopulacao = tamPopulacao;
        this.probMutacao = probMutacao;
        this.qtdeCruzamentos = qtdeCruzamentos;
        this.numeroGeracoes = numeroGeracoes;
    }

    public void executar() {
        if (this.cidades.isEmpty()) {
            System.err.println("Não há cidades carregadas. Encerrando execução.");
            return;
        }
        criarPopulacao();

        System.out.println("População inicial:");
        mostraPopulacao();

        for (int i = 0; i < this.numeroGeracoes; i++) {
            novaPopulacao();

            // Mostra a evolução a cada 10 gerações (e na última)
            if (i % 10 == 0 || i == this.numeroGeracoes - 1) {
                int melhorDaGeracao = obterMelhor();
                double distanciaMelhor = calcularDistanciaTotal(populacao.get(melhorDaGeracao));
                System.out.printf("Geração %d -> melhor distância: %.2f%n", i, distanciaMelhor);
            }
        }

        int melhor = obterMelhor();
        System.out.println("\nMelhor solução encontrada:");
        mostrarRota(populacao.get(melhor));
    }

    public void carregarCidades(String arquivo) {
        // Tenta primeiro como arquivo comum (relativo ao diretório de trabalho do projeto).
        // Se não encontrar, tenta como recurso do classpath (caso o .csv esteja dentro de src).
        try (InputStream is = abrirArquivoCidades(arquivo);
             BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {

            String linha;
            while ((linha = br.readLine()) != null) {
                if (linha.trim().isEmpty()) continue;
                String[] dados = linha.split(",");
                String nome = dados[0].trim();
                double x = Double.parseDouble(dados[1].trim());
                double y = Double.parseDouble(dados[2].trim());
                Cidade cidade = new Cidade(nome, x, y);
                cidades.add(cidade);
                System.out.println("Carregada: " + cidade);
            }
        } catch (IOException e) {
            System.err.println("Erro ao carregar '" + arquivo + "': " + e.getMessage());
        }

        if (cidades.isEmpty()) {
            System.err.println("ATENÇÃO: nenhuma cidade foi carregada. Verifique se '" + arquivo
                    + "' está na raiz do projeto (mesmo nível da pasta 'src') "
                    + "ou dentro da pasta 'src' (para ser encontrado via classpath).");
        }
    }

    private InputStream abrirArquivoCidades(String arquivo) throws IOException {
        File f = new File(arquivo);
        if (f.exists()) {
            return new FileInputStream(f);
        }
        InputStream is = getClass().getClassLoader().getResourceAsStream(arquivo);
        if (is != null) {
            return is;
        }
        throw new FileNotFoundException(arquivo + " (não encontrado nem como arquivo nem no classpath)");
    }

    private ArrayList<Cidade> criarCromossomo() {
        ArrayList<Cidade> cromossomo = new ArrayList<>(this.cidades);
        Collections.shuffle(cromossomo);
        return cromossomo;
    }

    private void criarPopulacao() {
        this.tamCromossomo = this.cidades.size();
        this.populacao.clear();
        for (int i = 0; i < this.tamPopulacao; i++) {
            this.populacao.add(criarCromossomo());
        }
    }

    private void mostraPopulacao() {
        for (int i = 0; i < this.populacao.size(); i++) {
            ArrayList<Cidade> individuo = this.populacao.get(i);
            double fit = fitness(individuo);
            double distancia = calcularDistanciaTotal(individuo);
            System.out.printf("Indivíduo %d | Fitness: %.6f | Distância: %.2f%n", i, fit, distancia);
        }
        System.out.println("-------------------------------");
    }

    private double calcularDistancia(Cidade a, Cidade b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        return Math.sqrt(dx * dx + dy * dy);
    }

    // Soma as distâncias entre cidades consecutivas da rota, incluindo o retorno da última para a primeira
    private double calcularDistanciaTotal(ArrayList<Cidade> cromossomo) {
        double distanciaTotal = 0;
        for (int i = 0; i < cromossomo.size() - 1; i++) {
            distanciaTotal += calcularDistancia(cromossomo.get(i), cromossomo.get(i + 1));
        }
        // retorno à cidade inicial
        distanciaTotal += calcularDistancia(cromossomo.get(cromossomo.size() - 1), cromossomo.get(0));
        return distanciaTotal;
    }

    private double fitness(ArrayList<Cidade> cromossomo) {
        double distanciaTotal = calcularDistanciaTotal(cromossomo);
        // Quanto menor a distância, melhor, assim retorna-se o inverso.
        return (1.0 / distanciaTotal);
    }

    //------------------------------

    // Constrói a roleta viciada: cada indivíduo ocupa um número de "fatias"
    // proporcional ao seu fitness relativo dentro da população.
    private void gerarRoleta() {
        this.roletaVirtual.clear();

        double somaFitness = 0;
        for (ArrayList<Cidade> individuo : this.populacao) {
            somaFitness += fitness(individuo);
        }

        for (int i = 0; i < this.populacao.size(); i++) {
            double fit = fitness(this.populacao.get(i));
            int fatias = (int) Math.round((fit / somaFitness) * 100);
            for (int j = 0; j < fatias; j++) {
                this.roletaVirtual.add(i);
            }
        }

        // Garantia contra arredondamentos que zerem a roleta
        if (this.roletaVirtual.isEmpty()) {
            for (int i = 0; i < this.populacao.size(); i++) {
                this.roletaVirtual.add(i);
            }
        }
    }

    private int roleta() {
        int indice = rand.nextInt(this.roletaVirtual.size());
        return this.roletaVirtual.get(indice);
    }

    //------------------------------

    public ArrayList<ArrayList<Cidade>> cruzamentoPMX(ArrayList<Cidade> pai1, ArrayList<Cidade> pai2) {
        int tamanho = pai1.size();
        Random rand = new Random();

        // Gerar dois pontos de corte distintos
        int corte1 = rand.nextInt(tamanho);
        int corte2 = rand.nextInt(tamanho);

        if (corte1 > corte2) {
            int temp = corte1;
            corte1 = corte2;
            corte2 = temp;
        }

        // Inicializar filhos com valores nulos
        ArrayList<Cidade> filho1 = new ArrayList<>(Collections.nCopies(tamanho, null));
        ArrayList<Cidade> filho2 = new ArrayList<>(Collections.nCopies(tamanho, null));

        // Copiar segmento entre os cortes
        for (int i = corte1; i <= corte2; i++) {
            filho1.set(i, pai2.get(i));
            filho2.set(i, pai1.get(i));
        }

        // Preencher o restante dos genes respeitando a permutação
        preencherPMX(filho1, pai1, pai2);
        preencherPMX(filho2, pai2, pai1);

        // Retornar os filhos
        ArrayList<ArrayList<Cidade>> filhos = new ArrayList<>();
        filhos.add(filho1);
        filhos.add(filho2);
        return filhos;
    }

    private void preencherPMX(ArrayList<Cidade> filho, ArrayList<Cidade> paiDeOrigem, ArrayList<Cidade> paiDoSegmento) {
        for (int i = 0; i < paiDeOrigem.size(); i++) {
            if (filho.get(i) == null) {
                Cidade geneAInserir = paiDeOrigem.get(i);
                while (filho.contains(geneAInserir)) {
                    int indexNoPaiSegmento = paiDoSegmento.indexOf(geneAInserir);
                    geneAInserir = paiDeOrigem.get(indexNoPaiSegmento);
                }
                filho.set(i, geneAInserir);
            }
        }
    }

    // Mutação por troca (swap) de duas posições do cromossomo
    private void mutacao(ArrayList<Cidade> cromossomo) {
        int pos1 = rand.nextInt(cromossomo.size());
        int pos2 = rand.nextInt(cromossomo.size());
        Cidade temp = cromossomo.get(pos1);
        cromossomo.set(pos1, cromossomo.get(pos2));
        cromossomo.set(pos2, temp);
    }

    private int obterMelhor() {
        int melhor = 0;
        double melhorFitness = fitness(this.populacao.get(0));
        for (int i = 1; i < this.populacao.size(); i++) {
            double fit = fitness(this.populacao.get(i));
            if (fit > melhorFitness) {
                melhorFitness = fit;
                melhor = i;
            }
        }
        return melhor;
    }

    private int obterPior() {
        int pior = 0;
        double piorFitness = fitness(this.populacao.get(0));
        for (int i = 1; i < this.populacao.size(); i++) {
            double fit = fitness(this.populacao.get(i));
            if (fit < piorFitness) {
                piorFitness = fit;
                pior = i;
            }
        }
        return pior;
    }

    // Substitui a população atual pela nova geração produzida pelos operadores genéticos
    private void novaPopulacao() {
        operadoresGeneticos();
    }

    // Seleção (roleta) + Cruzamento (PMX) + Mutação (swap), com elitismo
    private void operadoresGeneticos() {
        gerarRoleta();

        ArrayList<ArrayList<Cidade>> novaGeracao = new ArrayList<>();

        // Elitismo: preserva o melhor indivíduo da geração atual
        int idxMelhor = obterMelhor();
        novaGeracao.add(new ArrayList<>(this.populacao.get(idxMelhor)));

        // Realiza os cruzamentos definidos por qtdeCruzamentos
        for (int i = 0; i < this.qtdeCruzamentos && novaGeracao.size() < this.tamPopulacao; i++) {
            int idxPai1 = roleta();
            int idxPai2 = roleta();

            ArrayList<Cidade> pai1 = this.populacao.get(idxPai1);
            ArrayList<Cidade> pai2 = this.populacao.get(idxPai2);

            ArrayList<ArrayList<Cidade>> filhos = cruzamentoPMX(pai1, pai2);

            for (ArrayList<Cidade> filho : filhos) {
                if (rand.nextInt(100) < this.probMutacao) {
                    mutacao(filho);
                }
                if (novaGeracao.size() < this.tamPopulacao) {
                    novaGeracao.add(filho);
                }
            }
        }

        // Se ainda não atingiu o tamanho da população, completa via roleta
        while (novaGeracao.size() < this.tamPopulacao) {
            int idx = roleta();
            novaGeracao.add(new ArrayList<>(this.populacao.get(idx)));
        }

        this.populacao = novaGeracao;
    }

    private void mostrarRota(ArrayList<Cidade> rota) {
        StringBuilder sb = new StringBuilder("Rota:\n");
        for (Cidade c : rota) {
            sb.append(c.getNome()).append(" -> ");
        }
        sb.append(rota.get(0).getNome()); // retorna à cidade inicial
        System.out.println(sb.toString());

        double distanciaTotal = calcularDistanciaTotal(rota);
        System.out.printf("\nDistância total: %.2f%n", distanciaTotal);
    }

    public static void main(String[] args) {
        AGtsp ag = new AGtsp(50, 5, 10, 100); // população, mutação, cruzamentos, gerações
        ag.carregarCidades("cidades.csv");    // caminho do arquivo CSV
        ag.executar();
    }
}