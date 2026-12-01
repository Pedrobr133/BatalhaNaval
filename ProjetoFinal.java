import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.swing.*;
import javax.swing.Timer;

public class ProjetoFinal {

    static int tiro;
    static int tiroM;
    static int acertos = 0;
    static int acertosM = 0;
    static int totalPartes;
    static int Tlinha;
    static int Tcoluna;
    static int[][] tabuleiro;          // campo do inimigo: 0 = água, diferente de 0 = barco
    static int[][] tabuleiroUsuario;   // seu campo: > 0 = id do barco, -1 = barco atingido, -2 = tiro na água
    static boolean[][] jaAtirou;       // casas do campo inimigo onde você já atirou

    static final Random rand = new Random();

    static boolean contraMaquina = false;
    static boolean vezDaMaquina = false;   // enquanto true, os cliques no campo do inimigo são ignorados
    static boolean jogoAcabou = false;
    static int geracao = 0;                // muda ao sair ou reiniciar: descarta jogadas agendadas
    static int tokens = 0;                 // Tokens Piratas ganhos (só enquanto o programa está aberto)

    // Frota e tiros da partida
    static int[] frota;
    static int tirosPartida;
    static int ultLinha, ultColuna, ultTiros;
    static int[] ultFrota;

    // IA da máquina: casas vizinhas de acertos anteriores, atacadas antes de sortear
    static ArrayDeque<int[]> vizinho = new ArrayDeque<>();

    // Fase de posicionamento
    static int[] restantes;
    static int totalBarcos;
    static int selecionado = -1;
    static int proximoId = 1;

    // Barcos (para desenhar): um objeto por barco
    static final ArrayList<Barco> barcosInimigo = new ArrayList<>();
    static final ArrayList<Barco> barcosUsuario = new ArrayList<>();
    static Barco[][] barcoInimigoCel;
    static Barco[][] barcoUsuarioCel;

    static final String[] NOMES = {"", "Submarino", "Destroier", "Cruzador", "Encouraçado", "Porta-aviões"};

    // Interface
    static JFrame janela = new JFrame("Batalha Naval");
    static Campo campoAtaque, campoMeu, campoPosicao;
    static JLabel lblStatus, lblResultado, lblAviso, lblContagem;
    static CardLayout rodapeCards;
    static JPanel rodape;
    static CartaoBarco[] cartoes;
    static BotaoEstilo btnComecar;
    static String mensagemStatus = "";

    // Cores do tema
    static final Color NAVY = new Color(8, 30, 62);
    static final Color OURO = new Color(236, 188, 64);
    static final Color OURO_ESC = new Color(140, 98, 20);
    static final Color AGUA_TOPO = new Color(56, 150, 214);
    static final Color AGUA_FUNDO = new Color(16, 78, 148);

    // Timer simples para atualizar efeitos de respingo e explosão
    static final Timer animacao = new Timer(50, e -> janela.getContentPane().repaint());

    static class Barco {
        final int id, tamanho, linha, coluna;
        int atingidas = 0;
        boolean afundado = false;

        Barco(int id, int tamanho, int linha, int coluna) {
            this.id = id;
            this.tamanho = tamanho;
            this.linha = linha;
            this.coluna = coluna;
        }
    }

    enum Modo { POSICAO, ATAQUE, MEU }

    //  UTILIDADES
    static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    static void agendar(int ms, Runnable r) {
        final int g = geracao;
        Timer t = new Timer(ms, e -> {
            if (g == geracao) {
                r.run();
            }
        });
        t.setRepeats(false);
        t.start();
    }

    static String coordenada(int linha, int coluna) {
        return "" + (char) ('A' + linha) + (coluna + 1);
    }

    static void mostrarTela(JPanel painel, int w, int h) {
        janela.setContentPane(painel);
        Dimension d = janela.getSize();
        if (d.width != w || d.height != h) {
            janela.setSize(w, h);
            janela.setLocationRelativeTo(null);
        }
        janela.revalidate();
        janela.repaint();
    }

    static BotaoEstilo botao(String texto, Color cor, int w, int h) {
        BotaoEstilo b = new BotaoEstilo(texto, cor);
        b.setPreferredSize(new Dimension(w, h));
        b.setMinimumSize(new Dimension(w, h));
        b.setMaximumSize(new Dimension(w, h));
        return b;
    }

    static void desenharTextoCentralizado(Graphics2D g, String texto, Font fonte, int cx, int y, Color cor) {
        g.setFont(fonte);
        int sw = g.getFontMetrics().stringWidth(texto);
        int x = cx - sw / 2;
        g.setColor(new Color(0, 0, 0, 140));
        g.drawString(texto, x + 2, y + 2);
        g.setColor(cor);
        g.drawString(texto, x, y);
    }

    //  FLUXO DO JOGO
    static void fimDeJogo(boolean venceu) {
        vezDaMaquina = false;
        jogoAcabou = true;
        if (venceu) {
            tokens++;
            agendar(1100, () -> mostrarVitoria());
        } else {
            agendar(900, () -> mostrarDerrota());
        }
    }

    static void mostrarVitoria() {
        mostrarTela(new TelaVitoria(), janela.getWidth(), janela.getHeight());
    }

    static void mostrarDerrota() {
        if (campoAtaque != null) {
            campoAtaque.revelar();
        }
        lblResultado.setText("Fim de jogo, você perdeu!");
        rodapeCards.show(rodape, "resultado");
    }

    static int calcularTotalPartes(int[] quantidades) {
        int total = 0;
        for (int i = 0; i < quantidades.length; i++) {
            int tamanho = 5 - i;
            total += tamanho * quantidades[i];
        }
        return total;
    }

    public static void main(String[] args) {
        janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        janela.setMinimumSize(new Dimension(640, 560));

        mostrarMenuEscolha();

        animacao.start();
        janela.setVisible(true);
    }

    public static void mostrarMenuEscolha() {
        geracao++;
        vezDaMaquina = false;
        jogoAcabou = true;

        PainelMar painel = new PainelMar(new Color(18, 66, 118), new Color(5, 20, 46));
        painel.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(7, 0, 7, 0);

        BotaoEstilo btnPequeno = botao("Fácil (6x6)", new Color(32, 104, 176), 300, 52);
        BotaoEstilo btnGrande = botao("Difícil (8x8)", new Color(24, 84, 150), 300, 52);
        BotaoEstilo btnSecreto = botao("Contra a máquina", new Color(176, 112, 28), 300, 52);
        BotaoEstilo btnAjuda = botao("Como jogar", new Color(56, 70, 96), 300, 42);

        btnPequeno.addActionListener(e -> configurarCampoBatalha(6, 6, 30, new int[]{1, 1, 1, 2, 4}, false));
        btnGrande.addActionListener(e -> configurarCampoBatalha(8, 8, 40, new int[]{1, 2, 2, 2, 6}, false));
        btnSecreto.addActionListener(e -> configurarMeuCampoBatalha(8, 8, 40, new int[]{1, 2, 2, 2, 6}));
        btnAjuda.addActionListener(e -> mostrarAjuda());

        painel.add(new Titulo(), gbc);
        painel.add(btnPequeno, gbc);
        painel.add(btnGrande, gbc);
        painel.add(btnSecreto, gbc);
        painel.add(btnAjuda, gbc);
        painel.add(new ContadorTokens(), gbc);

        janela.setTitle("Batalha Naval");
        mostrarTela(painel, 660, 700);
    }

    static void mostrarAjuda() {
        JLabel texto = new JLabel("<html><div style='width:360px'>"
                + "<b>Fácil:</b> tabuleiro 6x6 com 30 tiros.<br>"
                + "<b>Difícil:</b> tabuleiro 8x8 com 40 tiros.<br>"
                + "<b>Contra a máquina:</b> você posiciona a sua frota (8x8, 40 tiros) e troca tiros com a máquina. Você atira primeiro.<br><br>"
                + "Os barcos ficam sempre na horizontal. Destrua todas as partes da frota inimiga para vencer e ganhar um Token Pirata. "
                + "Se os tiros acabarem antes disso, você perde.<br><br>"
                + "Acerto: explosão. Barco destruído: ele aparece e explode. Água: a casa fica mais clara."
                + "</div></html>");
        JOptionPane.showMessageDialog(janela, texto, "Como jogar", JOptionPane.INFORMATION_MESSAGE);
    }

    // maquina = true: partida contra a máquina (dois campos; a máquina responde sozinha)
    public static void configurarCampoBatalha(int linha, int coluna, int tiros, int[] quantidades, boolean maquina) {
        geracao++;
        Tlinha = linha;
        Tcoluna = coluna;
        tiro = tiros;
        acertos = 0;
        contraMaquina = maquina;
        vezDaMaquina = false;
        jogoAcabou = false;
        mensagemStatus = "";
        totalPartes = calcularTotalPartes(quantidades);

        ultLinha = linha;
        ultColuna = coluna;
        ultTiros = tiros;
        ultFrota = quantidades.clone();

        tabuleiro = new int[Tlinha][Tcoluna];
        jaAtirou = new boolean[Tlinha][Tcoluna];
        barcoInimigoCel = new Barco[Tlinha][Tcoluna];
        barcosInimigo.clear();

        posicionarBarcos(quantidades);

        if (contraMaquina) {
            tiroM = tiros;
            acertosM = 0;
            vizinho.clear();
        }

        JPanel tela = criarTelaPartida();
        atualizarTitulo();
        mostrarTela(tela, contraMaquina ? 1060 : 760, contraMaquina ? 700 : 820);
    }

    // Sorteio dos barcos do inimigo
    public static void posicionarBarcos(int[] quantidades) {
        int[] tamanhos = {5, 4, 3, 2, 1};

        for (int i = 0; i < tamanhos.length; i++) {
            int tamanhoBarco = tamanhos[i];
            int quant = 0;

            while (quant < quantidades[i]) {
                int rlinha = rand.nextInt(Tlinha);
                int rcoluna = rand.nextInt(Tcoluna - (tamanhoBarco - 1));
                boolean livre = true;
                if (tabuleiro[rlinha][rcoluna] == 0) {
                    for (int j = 0; j <= tamanhoBarco - 1; j++) {
                        if (tabuleiro[rlinha][rcoluna + j] == 0) {
                            livre = true;
                        } else {
                            livre = false;
                            break;
                        }
                    }
                    if (livre) {
                        Barco b = new Barco(barcosInimigo.size() + 1, tamanhoBarco, rlinha, rcoluna);
                        for (int d = 0; d <= tamanhoBarco - 1; d++) {
                            tabuleiro[rlinha][rcoluna + d] = tamanhoBarco + 1;
                            barcoInimigoCel[rlinha][rcoluna + d] = b;
                        }
                        barcosInimigo.add(b);
                        quant++;
                    }
                }
            }
        }
    }

    public static void verificarTiros(int linha, int coluna) {
        if (vezDaMaquina || jogoAcabou || jaAtirou[linha][coluna]) {
            return;
        }

        jaAtirou[linha][coluna] = true;
        tiro--;
        int tipo = tabuleiro[linha][coluna];
        String coord = coordenada(linha, coluna);

        if (tipo == 0) {
            campoAtaque.efeitoAgua(linha, coluna);
            mensagemStatus = coord + ": Água!";
        } else {
            acertos++;
            Barco b = barcoInimigoCel[linha][coluna];
            b.atingidas++;
            if (b.atingidas == b.tamanho) {
                b.afundado = true;
                campoAtaque.efeitoAfundar(b);
                mensagemStatus = coord + ": Você destruiu um " + NOMES[b.tamanho] + "!";
            } else {
                campoAtaque.efeitoAcerto(linha, coluna);
                mensagemStatus = coord + ": Acertou!";
            }
        }
        atualizarTitulo();

        if (acertos == totalPartes) {
            fimDeJogo(true);
            return;
        }

        if (contraMaquina) {
            vezDaMaquina = true;
            agendar(900, () -> ataque());
        } else if (tiro == 0) {
            fimDeJogo(false);
        }
    }

    public static void atualizarTitulo() {
        String titulo = "Batalha Naval - Tiros restantes: " + tiro + " - Acertos: " + acertos + "/" + totalPartes;
        if (contraMaquina) {
            titulo += "  |  Máquina: tiros " + tiroM + " - acertos " + acertosM + "/" + totalPartes;
        }
        janela.setTitle(titulo);

        if (lblStatus != null) {
            String s = mensagemStatus.isEmpty() ? "" : mensagemStatus + "      ";
            s += "Você: " + tiro + " tiros, " + acertos + "/" + totalPartes + " acertos";
            if (contraMaquina) {
                s += "      Máquina: " + tiroM + " tiros, " + acertosM + "/" + totalPartes + " acertos";
            }
            lblStatus.setText(s);
        }
    }

    //  POSICIONAMENTO DOS BARCOS DO USUÁRIO
    public static void configurarMeuCampoBatalha(int linha, int coluna, int tiros, int[] quantidades) {
        geracao++;
        Tlinha = linha;
        Tcoluna = coluna;
        tiro = tiros;
        acertos = 0;
        jogoAcabou = true;
        vezDaMaquina = false;

        frota = quantidades.clone();
        tirosPartida = tiros;

        tabuleiroUsuario = new int[Tlinha][Tcoluna];
        barcoUsuarioCel = new Barco[Tlinha][Tcoluna];
        barcosUsuario.clear();

        JPanel painelPosicao = criarPaineldePosicao(quantidades);
        mostrarTela(painelPosicao, 1060, 760);
    }

    public static JPanel criarPaineldePosicao(int[] quantidades) {
        restantes = quantidades.clone();
        totalBarcos = 0;
        for (int q : restantes) totalBarcos += q;
        proximoId = 1;
        selecionado = -1;

        PainelMar raiz = new PainelMar(new Color(18, 66, 118), new Color(5, 20, 46));
        raiz.setLayout(new BorderLayout(14, 8));
        raiz.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JLabel instrucoes = new JLabel("<html>"
                + "1) Escolha o barco no painel da direita.<br>"
                + "2) Clique numa casa vazia: o barco começa ali e segue para a <b>direita</b>.<br>"
                + "3) Para <b>remover</b> um barco, clique em qualquer parte dele.<br>"
                + "4) O botão \"Começar\" só libera quando todos os barcos estiverem posicionados."
                + "</html>");
        instrucoes.setForeground(new Color(225, 238, 250));
        instrucoes.setFont(new Font("SansSerif", Font.PLAIN, 14));
        lblAviso = new JLabel(" ");
        lblAviso.setForeground(new Color(255, 170, 150));
        lblAviso.setFont(new Font("SansSerif", Font.BOLD, 14));
        JPanel topo = new JPanel();
        topo.setLayout(new BoxLayout(topo, BoxLayout.Y_AXIS));
        topo.setOpaque(false);
        topo.add(instrucoes);
        topo.add(Box.createVerticalStrut(4));
        topo.add(lblAviso);
        raiz.add(topo, BorderLayout.NORTH);

        campoPosicao = new Campo(Modo.POSICAO, Tlinha, Tcoluna);
        raiz.add(campoPosicao, BorderLayout.CENTER);

        JPanel lateral = new JPanel();
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        lateral.setOpaque(false);
        lateral.setPreferredSize(new Dimension(290, 400));

        cartoes = new CartaoBarco[restantes.length];
        for (int i = 0; i < restantes.length; i++) {
            cartoes[i] = new CartaoBarco(i);
            cartoes[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            lateral.add(cartoes[i]);
            lateral.add(Box.createVerticalStrut(6));
        }

        lblContagem = new JLabel();
        lblContagem.setForeground(Color.WHITE);
        lblContagem.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblContagem.setAlignmentX(Component.LEFT_ALIGNMENT);
        lateral.add(Box.createVerticalStrut(6));
        lateral.add(lblContagem);
        lateral.add(Box.createVerticalStrut(10));

        BotaoEstilo btnAleatorio = botao("Posicionar aleatório", new Color(32, 104, 176), 270, 40);
        BotaoEstilo btnLimpar = botao("Limpar tudo", new Color(56, 70, 96), 270, 40);
        btnComecar = botao("Começar", new Color(30, 120, 64), 270, 48);
        BotaoEstilo btnMenu = botao("Menu", new Color(150, 50, 40), 270, 40);
        btnComecar.setEnabled(false);

        btnAleatorio.addActionListener(e -> {
            preencherAleatorio();
            lblAviso.setText(" ");
        });
        btnLimpar.addActionListener(e -> {
            limparTudo();
            atualizarPainelPosicao();
            lblAviso.setText(" ");
        });
        btnComecar.addActionListener(e -> iniciarJogoComMeuCampo());
        btnMenu.addActionListener(e -> mostrarMenuEscolha());

        for (BotaoEstilo b : new BotaoEstilo[]{btnAleatorio, btnLimpar, btnComecar, btnMenu}) {
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            lateral.add(b);
            lateral.add(Box.createVerticalStrut(8));
        }

        raiz.add(lateral, BorderLayout.EAST);

        atualizarPainelPosicao();
        return raiz;
    }

    static void cliqueNaCasa(int linha, int coluna) {
        int id = tabuleiroUsuario[linha][coluna];
        String erro = null;
        if (id != 0) {
            removerBarco(id);
        } else {
            erro = colocarBarco(linha, coluna);
        }
        atualizarPainelPosicao();
        if (lblAviso != null) {
            lblAviso.setText(erro == null ? " " : erro);
        }
    }

    static String colocarBarco(int linha, int coluna) {
        if (selecionado == -1) {
            return "Todos os barcos já foram posicionados. Remova um barco para mudar de lugar.";
        }

        int tamanho = 5 - selecionado;

        if (coluna + tamanho > Tcoluna) {
            return "O barco não cabe aqui, ele passaria da borda do tabuleiro.";
        }

        for (int j = 0; j < tamanho; j++) {
            if (tabuleiroUsuario[linha][coluna + j] != 0) {
                return "Neste local é impossível posicionar este barco (já existe outro barco).";
            }
        }

        posicionarMeuBarco(selecionado, linha, coluna);
        return null;
    }

    static void posicionarMeuBarco(int idx, int linha, int coluna) {
        int tamanho = 5 - idx;
        Barco b = new Barco(proximoId++, tamanho, linha, coluna);
        for (int j = 0; j < tamanho; j++) {
            tabuleiroUsuario[linha][coluna + j] = b.id;
            barcoUsuarioCel[linha][coluna + j] = b;
        }
        barcosUsuario.add(b);
        restantes[idx]--;
    }

    static void removerBarco(int id) {
        Barco alvo = null;
        for (Barco b : barcosUsuario) {
            if (b.id == id) {
                alvo = b;
            }
        }
        if (alvo == null) {
            return;
        }
        for (int j = 0; j < alvo.tamanho; j++) {
            tabuleiroUsuario[alvo.linha][alvo.coluna + j] = 0;
            barcoUsuarioCel[alvo.linha][alvo.coluna + j] = null;
        }
        barcosUsuario.remove(alvo);
        restantes[5 - alvo.tamanho]++;
    }

    static void limparTudo() {
        tabuleiroUsuario = new int[Tlinha][Tcoluna];
        barcoUsuarioCel = new Barco[Tlinha][Tcoluna];
        barcosUsuario.clear();
        restantes = frota.clone();
        proximoId = 1;
        selecionado = -1;
    }

    static boolean cabe(int linha, int coluna, int tamanho) {
        for (int j = 0; j < tamanho; j++) {
            if (tabuleiroUsuario[linha][coluna + j] != 0) {
                return false;
            }
        }
        return true;
    }

    static void preencherAleatorio() {
        int[] tamanhos = {5, 4, 3, 2, 1};
        boolean ok = false;
        while (!ok) {
            limparTudo();
            ok = true;
            for (int i = 0; i < tamanhos.length && ok; i++) {
                int tam = tamanhos[i];
                while (restantes[i] > 0 && ok) {
                    boolean colocou = false;
                    for (int t = 0; t < 300 && !colocou; t++) {
                        int l = rand.nextInt(Tlinha);
                        int c = rand.nextInt(Tcoluna - (tam - 1));
                        if (cabe(l, c, tam)) {
                            posicionarMeuBarco(i, l, c);
                            colocou = true;
                        }
                    }
                    if (!colocou) {
                        ok = false;
                    }
                }
            }
        }
        atualizarPainelPosicao();
    }

    static void atualizarPainelPosicao() {
        if (selecionado == -1 || restantes[selecionado] == 0) {
            selecionado = -1;
            for (int i = 0; i < restantes.length; i++) {
                if (restantes[i] > 0) {
                    selecionado = i;
                    break;
                }
            }
        }

        int faltam = 0;
        for (int i = 0; i < restantes.length; i++) {
            faltam += restantes[i];
        }

        int posicionados = totalBarcos - faltam;
        lblContagem.setText("Posicionados: " + posicionados + " / " + totalBarcos);
        btnComecar.setEnabled(faltam == 0);
        for (CartaoBarco c : cartoes) {
            c.repaint();
        }
    }

    static void iniciarJogoComMeuCampo() {
        configurarCampoBatalha(Tlinha, Tcoluna, tirosPartida, frota, true);
    }

    //  TELA DA PARTIDA
    static JPanel criarTelaPartida() {
        PainelMar raiz = new PainelMar(new Color(16, 60, 110), new Color(4, 18, 42));
        raiz.setLayout(new BorderLayout(0, 6));
        raiz.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        BotaoEstilo btnMenu = botao("Menu", new Color(150, 50, 40), 100, 38);
        BotaoEstilo btnReiniciar = botao("Reiniciar", new Color(32, 104, 176), 120, 38);
        btnMenu.addActionListener(e -> confirmarMenu());
        btnReiniciar.addActionListener(e -> confirmarReiniciar());

        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        esquerda.setOpaque(false);
        esquerda.add(btnMenu);
        esquerda.add(btnReiniciar);

        JLabel titulo = new JLabel("BATALHA NAVAL", SwingConstants.RIGHT);
        titulo.setFont(new Font("Serif", Font.BOLD, 24));
        titulo.setForeground(OURO);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.add(esquerda, BorderLayout.WEST);
        barra.add(titulo, BorderLayout.EAST);
        raiz.add(barra, BorderLayout.NORTH);

        campoAtaque = new Campo(Modo.ATAQUE, Tlinha, Tcoluna);
        JPanel centro;
        if (contraMaquina) {
            campoMeu = new Campo(Modo.MEU, Tlinha, Tcoluna);
            centro = new JPanel(new GridLayout(1, 2, 16, 0));
            centro.setOpaque(false);
            centro.add(comTitulo("Campo do inimigo: atire aqui", campoAtaque));
            centro.add(comTitulo("Seu campo", campoMeu));
        } else {
            campoMeu = null;
            centro = comTitulo("Campo do inimigo: atire aqui", campoAtaque);
        }
        raiz.add(centro, BorderLayout.CENTER);

        rodapeCards = new CardLayout();
        rodape = new JPanel(rodapeCards);
        rodape.setOpaque(false);
        rodape.setPreferredSize(new Dimension(100, 62));

        lblStatus = new JLabel(" ", SwingConstants.CENTER);
        lblStatus.setFont(new Font("SansSerif", Font.BOLD, 17));
        lblStatus.setForeground(Color.WHITE);
        JPanel pStatus = new JPanel(new BorderLayout());
        pStatus.setOpaque(false);
        pStatus.add(lblStatus, BorderLayout.CENTER);

        lblResultado = new JLabel(" ", SwingConstants.CENTER);
        lblResultado.setFont(new Font("Serif", Font.BOLD, 26));
        lblResultado.setForeground(OURO);
        BotaoEstilo btnDeNovo = botao("Jogar de novo", new Color(30, 120, 64), 170, 40);
        BotaoEstilo btnVoltar = botao("Menu", new Color(150, 50, 40), 110, 40);
        btnDeNovo.addActionListener(e -> jogarDeNovo());
        btnVoltar.addActionListener(e -> mostrarMenuEscolha());
        JPanel pResultado = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 8));
        pResultado.setOpaque(false);
        pResultado.add(lblResultado);
        pResultado.add(btnDeNovo);
        pResultado.add(btnVoltar);

        rodape.add(pStatus, "status");
        rodape.add(pResultado, "resultado");
        rodapeCards.show(rodape, "status");
        raiz.add(rodape, BorderLayout.SOUTH);

        return raiz;
    }

    static JPanel comTitulo(String texto, Campo campo) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(texto, SwingConstants.CENTER);
        l.setFont(new Font("SansSerif", Font.BOLD, 16));
        l.setForeground(new Color(255, 232, 170));
        p.add(l, BorderLayout.NORTH);
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    static void confirmarMenu() {
        if (!jogoAcabou) {
            int r = JOptionPane.showConfirmDialog(janela, "Desistir da partida e voltar ao menu?",
                    "Voltar ao menu", JOptionPane.YES_NO_OPTION);
            if (r != JOptionPane.YES_OPTION) {
                return;
            }
        }
        mostrarMenuEscolha();
    }

    static void confirmarReiniciar() {
        if (!jogoAcabou) {
            int r = JOptionPane.showConfirmDialog(janela, "Reiniciar a partida?",
                    "Reiniciar", JOptionPane.YES_NO_OPTION);
            if (r != JOptionPane.YES_OPTION) {
                return;
            }
        }
        reiniciarPartida();
    }

    static void reiniciarPartida() {
        if (contraMaquina) {
            restaurarMinhaFrota();
            iniciarJogoComMeuCampo();
        } else {
            configurarCampoBatalha(ultLinha, ultColuna, ultTiros, ultFrota, false);
        }
    }

    static void restaurarMinhaFrota() {
        tabuleiroUsuario = new int[Tlinha][Tcoluna];
        for (Barco b : barcosUsuario) {
            b.atingidas = 0;
            b.afundado = false;
            for (int k = 0; k < b.tamanho; k++) {
                tabuleiroUsuario[b.linha][b.coluna + k] = b.id;
            }
        }
    }

    static void jogarDeNovo() {
        if (contraMaquina) {
            configurarMeuCampoBatalha(Tlinha, Tcoluna, tirosPartida, frota);
        } else {
            configurarCampoBatalha(ultLinha, ultColuna, ultTiros, ultFrota, false);
        }
    }

    //  JOGADA DA MÁQUINA
    static void ataque() {
        if (jogoAcabou) {
            return;
        }
        tiroM--;

        int l = -1;
        int c = -1;

        while (!vizinho.isEmpty()) {
            int[] cand = vizinho.pop();
            if (tabuleiroUsuario[cand[0]][cand[1]] >= 0) {
                l = cand[0];
                c = cand[1];
                break;
            }
        }

        if (l == -1) {
            do {
                l = rand.nextInt(Tlinha);
                c = rand.nextInt(Tcoluna);
            } while (tabuleiroUsuario[l][c] < 0);
        }

        String coord = coordenada(l, c);
        int alvo = tabuleiroUsuario[l][c];
        if (alvo == 0) {
            tabuleiroUsuario[l][c] = -2;
            campoMeu.efeitoAgua(l, c);
            mensagemStatus = "Máquina em " + coord + ": água";
        } else {
            Barco b = barcoUsuarioCel[l][c];
            tabuleiroUsuario[l][c] = -1;
            acertosM++;
            b.atingidas++;
            if (barcoAfundou(alvo)) {
                b.afundado = true;
                vizinho.clear();
                campoMeu.efeitoAfundar(b);
                mensagemStatus = "Máquina em " + coord + ": destruiu seu " + NOMES[b.tamanho] + "!";
            } else {
                adicionarVizinhos(l, c);
                campoMeu.efeitoAcerto(l, c);
                mensagemStatus = "Máquina em " + coord + ": acertou!";
            }
        }

        atualizarTitulo();
        vezDaMaquina = false;

        if (acertosM == totalPartes) {
            fimDeJogo(false);
        } else if (tiroM == 0) {
            fimDeJogo(false);
        }
    }

    static boolean barcoAfundou(int id) {
        for (int i = 0; i < Tlinha; i++) {
            for (int j = 0; j < Tcoluna; j++) {
                if (tabuleiroUsuario[i][j] == id) {
                    return false;
                }
            }
        }
        return true;
    }

    static void adicionarVizinhos(int l, int c) {
        int[][] direcoes = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        ArrayList<int[]> vizinhos = new ArrayList<>();

        for (int[] d : direcoes) {
            int nl = l + d[0];
            int nc = c + d[1];
            if (nl >= 0 && nl < Tlinha && nc >= 0 && nc < Tcoluna && tabuleiroUsuario[nl][nc] >= 0) {
                vizinhos.add(new int[]{nl, nc});
            }
        }

        Collections.shuffle(vizinhos, rand);
        for (int[] v : vizinhos) {
            vizinho.push(v);
        }
    }

    //  COMPONENTES VISUAIS SIMPLIFICADOS
    static class BotaoEstilo extends JButton {
        private boolean sobre = false;
        private final Color cor;

        BotaoEstilo(String texto, Color cor) {
            super(texto);
            this.cor = cor;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(new Font("SansSerif", Font.BOLD, 16));
            setForeground(Color.WHITE);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
                public void mouseExited(MouseEvent e) { sobre = false; repaint(); }
            });
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            Color base = !isEnabled() ? new Color(70, 80, 100) : (sobre ? cor.brighter() : cor);

            g.setColor(base);
            g.fillRoundRect(1, 1, w - 3, h - 3, 14, 14);
            g.setStroke(new BasicStroke(2f));
            g.setColor(isEnabled() ? OURO : new Color(110, 118, 135));
            g.drawRoundRect(1, 1, w - 3, h - 3, 14, 14);

            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g.setColor(isEnabled() ? Color.WHITE : new Color(170, 178, 190));
            g.drawString(getText(), tx, ty);
        }
    }

    // Fundo de mar simples com degradê e linhas de onda
    static class PainelMar extends JPanel {
        final Color topo, fundo;

        PainelMar(Color topo, Color fundo) {
            this.topo = topo;
            this.fundo = fundo;
            setOpaque(true);
        }

        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            int w = getWidth(), h = getHeight();
            g.setPaint(new GradientPaint(0, 0, topo, 0, h, fundo));
            g.fillRect(0, 0, w, h);

            g.setColor(new Color(255, 255, 255, 22));
            for (int y = 20; y < h; y += 36) {
                for (int x = 0; x < w; x += 60) {
                    g.drawArc(x, y, 40, 10, 0, 180);
                }
            }
        }
    }

    static class Titulo extends JComponent {
        Titulo() {
            setPreferredSize(new Dimension(580, 110));
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cx = getWidth() / 2;
            desenharTextoCentralizado(g, "BATALHA NAVAL", new Font("Serif", Font.BOLD, 52), cx, 58, OURO);
            desenharTextoCentralizado(g, "Vença e conquiste o Token Pirata", new Font("Serif", Font.ITALIC, 18), cx, 92, new Color(220, 236, 252));
        }
    }

    static class ContadorTokens extends JComponent {
        ContadorTokens() {
            setPreferredSize(new Dimension(320, 50));
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cx = getWidth() / 2;
            String s = "Tokens Piratas: " + tokens;
            g.setFont(new Font("SansSerif", Font.BOLD, 19));
            int sw = g.getFontMetrics().stringWidth(s);
            desenharMoeda(g, cx - sw / 2 - 24, 25, 17);
            g.setColor(new Color(255, 232, 170));
            g.drawString(s, cx - sw / 2 + 2, 32);
        }
    }

    // Cartão de escolha do barco
    static class CartaoBarco extends JComponent {
        final int idx;
        boolean sobre = false;

        CartaoBarco(int idx) {
            this.idx = idx;
            setPreferredSize(new Dimension(270, 60));
            setMaximumSize(new Dimension(270, 60));
            setMinimumSize(new Dimension(270, 60));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { sobre = true; repaint(); }
                public void mouseExited(MouseEvent e) { sobre = false; repaint(); }
                public void mousePressed(MouseEvent e) {
                    if (restantes != null && restantes[CartaoBarco.this.idx] > 0) {
                        selecionado = CartaoBarco.this.idx;
                        atualizarPainelPosicao();
                    }
                }
            });
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            int tam = 5 - idx;
            boolean vazio = restantes[idx] == 0;
            boolean sel = selecionado == idx;

            g.setColor(sel ? new Color(30, 78, 138) : new Color(14, 40, 78));
            g.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
            g.setStroke(new BasicStroke(sel ? 3f : 1.5f));
            g.setColor(sel ? OURO : (sobre ? new Color(150, 190, 230) : new Color(60, 100, 150)));
            g.drawRoundRect(1, 1, w - 3, h - 3, 12, 12);

            // faixa de água com o barco
            int cel = 28;
            int x = 12, y = 8;
            g.setColor(AGUA_FUNDO);
            g.fillRoundRect(x - 4, y, cel * 5 + 8, cel + 4, 8, 8);
            desenharBarco(g, tam, x, y + 2, tam * cel, cel, vazio);

            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.setColor(Color.WHITE);
            g.drawString(NOMES[tam] + " (" + tam + ")", 14, h - 8);
            String q = vazio ? "pronto" : "restam " + restantes[idx];
            g.setColor(vazio ? new Color(140, 230, 160) : OURO);
            g.drawString(q, w - 14 - g.getFontMetrics().stringWidth(q), h - 8);
        }
    }

    //  CAMPO (desenho simples com formas geométricas)
    static class Efeito {
        final int tipo, linha, coluna, duracao;   // 0 = água, 1 = acerto, 2 = barco destruído
        final long inicio;
        final Barco barco;

        Efeito(int tipo, int linha, int coluna, long inicio, int duracao, Barco barco) {
            this.tipo = tipo;
            this.linha = linha;
            this.coluna = coluna;
            this.inicio = inicio;
            this.duracao = duracao;
            this.barco = barco;
        }
    }

    static class Campo extends JPanel {
        final Modo modo;
        final int linhas, colunas;
        final ArrayList<Efeito> efeitos = new ArrayList<>();
        final long[][] marcaT;
        int hl = -1, hc = -1;
        boolean revelado = false;
        int cel, x0, y0;

        Campo(Modo modo, int linhas, int colunas) {
            this.modo = modo;
            this.linhas = linhas;
            this.colunas = colunas;
            this.marcaT = new long[linhas][colunas];
            setOpaque(false);
            setPreferredSize(new Dimension(colunas * 50 + 40, linhas * 50 + 40));
            if (modo != Modo.MEU) {
                setCursor(Cursor.getPredefinedCursor(modo == Modo.ATAQUE ? Cursor.CROSSHAIR_CURSOR : Cursor.HAND_CURSOR));
                addMouseMotionListener(new MouseMotionAdapter() {
                    public void mouseMoved(MouseEvent e) { atualizarHover(e); }
                    public void mouseDragged(MouseEvent e) { atualizarHover(e); }
                });
                addMouseListener(new MouseAdapter() {
                    public void mouseExited(MouseEvent e) { hl = -1; hc = -1; repaint(); }
                    public void mousePressed(MouseEvent e) {
                        geometria();
                        int[] p = casaEm(e.getX(), e.getY());
                        if (p == null) return;
                        if (Campo.this.modo == Modo.ATAQUE) {
                            verificarTiros(p[0], p[1]);
                        } else {
                            cliqueNaCasa(p[0], p[1]);
                        }
                    }
                });
            }
        }

        void atualizarHover(MouseEvent e) {
            geometria();
            int[] p = casaEm(e.getX(), e.getY());
            hl = p == null ? -1 : p[0];
            hc = p == null ? -1 : p[1];
            repaint();
        }

        void geometria() {
            int w = getWidth(), h = getHeight();
            int rot = 26;
            cel = Math.max(12, Math.min((w - rot - 14) / colunas, (h - rot - 14) / linhas));
            int largura = cel * colunas, altura = cel * linhas;
            x0 = rot + 4 + (w - rot - 8 - largura) / 2;
            y0 = rot + 2 + (h - rot - 8 - altura) / 2;
        }

        int[] casaEm(int px, int py) {
            if (px < x0 || py < y0) return null;
            int c = (px - x0) / cel;
            int l = (py - y0) / cel;
            if (l < 0 || l >= linhas || c < 0 || c >= colunas) return null;
            return new int[]{l, c};
        }

        void efeitoAgua(int l, int c) {
            long t = System.currentTimeMillis();
            marcaT[l][c] = t;
            efeitos.add(new Efeito(0, l, c, t, 600, null));
        }

        void efeitoAcerto(int l, int c) {
            long t = System.currentTimeMillis();
            marcaT[l][c] = t;
            efeitos.add(new Efeito(1, l, c, t, 550, null));
        }

        void efeitoAfundar(Barco b) {
            long t = System.currentTimeMillis();
            efeitos.add(new Efeito(2, b.linha, b.coluna, t, 900, b));
        }

        void revelar() {
            revelado = true;
            repaint();
        }

        boolean atirada(int l, int c) {
            if (modo == Modo.ATAQUE) return jaAtirou != null && jaAtirou[l][c];
            return tabuleiroUsuario[l][c] < 0;
        }

        boolean acerto(int l, int c) {
            if (modo == Modo.ATAQUE) return tabuleiro[l][c] != 0;
            return tabuleiroUsuario[l][c] == -1;
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            geometria();
            long t = System.currentTimeMillis();

            pintarMoldura(g);
            pintarAgua(g);
            pintarAguaClara(g, t);
            pintarGrade(g);
            pintarBarcos(g);
            pintarFogo(g);
            pintarEfeitos(g, t);
            pintarHover(g);
        }

        void pintarMoldura(Graphics2D g) {
            int larg = cel * colunas, alt = cel * linhas;
            g.setColor(NAVY);
            g.fillRoundRect(x0 - 6, y0 - 6, larg + 12, alt + 12, 14, 14);
            g.setColor(OURO_ESC);
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(x0 - 6, y0 - 6, larg + 12, alt + 12, 14, 14);

            g.setFont(new Font("SansSerif", Font.BOLD, Math.max(10, cel / 3)));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(OURO);
            for (int c = 0; c < colunas; c++) {
                String s = String.valueOf(c + 1);
                g.drawString(s, x0 + c * cel + (cel - fm.stringWidth(s)) / 2, y0 - 11);
            }
            for (int l = 0; l < linhas; l++) {
                String s = String.valueOf((char) ('A' + l));
                g.drawString(s, x0 - 16 - fm.stringWidth(s) / 2, y0 + l * cel + cel / 2 + fm.getAscent() / 2 - 2);
            }
        }

        void pintarAgua(Graphics2D g) {
            int larg = cel * colunas, alt = cel * linhas;
            g.setPaint(new GradientPaint(0, y0, AGUA_TOPO, 0, y0 + alt, AGUA_FUNDO));
            g.fillRect(x0, y0, larg, alt);

            // Ondas simples em cada casa
            g.setColor(new Color(255, 255, 255, 45));
            g.setStroke(new BasicStroke(1.3f));
            for (int l = 0; l < linhas; l++) {
                for (int c = 0; c < colunas; c++) {
                    int cx = x0 + c * cel;
                    int cy = y0 + l * cel;
                    g.drawArc(cx + cel / 6, cy + cel / 3, cel / 3, cel / 6, 0, 180);
                    g.drawArc(cx + cel / 2, cy + (cel * 2) / 3, cel / 3, cel / 6, 0, 180);
                }
            }
        }

        // Casas com tiro na água ficam mais claras após a animação
        void pintarAguaClara(Graphics2D g, long t) {
            for (int l = 0; l < linhas; l++) {
                for (int c = 0; c < colunas; c++) {
                    if (!atirada(l, c) || acerto(l, c)) continue;
                    if (marcaT[l][c] != 0 && t - marcaT[l][c] < 250) continue;
                    int x = x0 + c * cel, y = y0 + l * cel;
                    g.setColor(new Color(190, 240, 255, 145));
                    g.fillRect(x, y, cel, cel);
                    g.setColor(new Color(255, 255, 255, 190));
                    g.setStroke(new BasicStroke(1.8f));
                    int m = cel / 3;
                    g.drawOval(x + m, y + m, cel - 2 * m, cel - 2 * m);
                }
            }
        }

        void pintarGrade(Graphics2D g) {
            g.setStroke(new BasicStroke(1f));
            g.setColor(new Color(255, 255, 255, 55));
            for (int l = 0; l <= linhas; l++) {
                g.drawLine(x0, y0 + l * cel, x0 + colunas * cel, y0 + l * cel);
            }
            for (int c = 0; c <= colunas; c++) {
                g.drawLine(x0 + c * cel, y0, x0 + c * cel, y0 + linhas * cel);
            }
        }

        void pintarBarcos(Graphics2D g) {
            ArrayList<Barco> navios = (modo == Modo.ATAQUE) ? barcosInimigo : barcosUsuario;
            for (Barco b : navios) {
                boolean visivel = modo != Modo.ATAQUE || b.afundado || revelado;
                if (!visivel) continue;
                int x = x0 + b.coluna * cel;
                int y = y0 + b.linha * cel;
                desenharBarco(g, b.tamanho, x, y, b.tamanho * cel, cel, b.afundado);
            }
        }

        // Marca de fogo simples nas casas atingidas
        void pintarFogo(Graphics2D g) {
            for (int l = 0; l < linhas; l++) {
                for (int c = 0; c < colunas; c++) {
                    if (!atirada(l, c) || !acerto(l, c)) continue;
                    int cx = x0 + c * cel + cel / 2;
                    int cy = y0 + l * cel + cel / 2;
                    desenharFogo(g, cx, cy, cel / 3);
                }
            }
        }

        void pintarEfeitos(Graphics2D g, long t) {
            for (int i = efeitos.size() - 1; i >= 0; i--) {
                Efeito e = efeitos.get(i);
                if (t > e.inicio + e.duracao) {
                    efeitos.remove(i);
                    continue;
                }
                double p = clamp((t - e.inicio) / (double) e.duracao);
                int cx = x0 + e.coluna * cel + cel / 2;
                int cy = y0 + e.linha * cel + cel / 2;

                if (e.tipo == 0) {
                    desenharRespingo(g, cx, cy, cel, p);
                } else if (e.tipo == 1) {
                    desenharExplosao(g, cx, cy, (int) (cel * 0.55), p);
                } else {
                    // Barco inteiro explodindo
                    Barco b = e.barco;
                    for (int k = 0; k < b.tamanho; k++) {
                        int bx = x0 + (b.coluna + k) * cel + cel / 2;
                        int by = y0 + b.linha * cel + cel / 2;
                        desenharExplosao(g, bx, by, (int) (cel * 0.68), p);
                    }
                }
            }
        }

        void pintarHover(Graphics2D g) {
            if (hl < 0 || hc < 0) return;
            int x = x0 + hc * cel, y = y0 + hl * cel;
            if (modo == Modo.ATAQUE) {
                if (jogoAcabou || vezDaMaquina || jaAtirou[hl][hc]) return;
                g.setColor(new Color(255, 255, 255, 55));
                g.fillRect(x, y, cel, cel);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2f));
                g.drawRect(x + 2, y + 2, cel - 4, cel - 4);
            } else if (modo == Modo.POSICAO) {
                if (tabuleiroUsuario[hl][hc] != 0) {
                    Barco b = barcoUsuarioCel[hl][hc];
                    if (b != null) {
                        g.setColor(new Color(230, 60, 50, 90));
                        g.fillRect(x0 + b.coluna * cel, y0 + b.linha * cel, b.tamanho * cel, cel);
                    }
                    return;
                }
                if (selecionado == -1) return;
                int tam = 5 - selecionado;
                boolean ok = hc + tam <= colunas && cabe(hl, hc, tam);
                int n = Math.min(tam, colunas - hc);
                g.setColor(ok ? new Color(80, 230, 120, 100) : new Color(240, 60, 50, 110));
                g.fillRect(x, y, n * cel, cel);
            }
        }
    }

    //  TELA DE VITÓRIA SIMPLIFICADA
    static class TelaVitoria extends PainelMar {
        TelaVitoria() {
            super(new Color(24, 76, 130), new Color(6, 22, 50));
            setLayout(new BorderLayout());

            BotaoEstilo again = botao("Jogar de novo", new Color(30, 120, 64), 210, 48);
            BotaoEstilo menu = botao("Voltar ao menu", new Color(150, 50, 40), 210, 48);
            again.addActionListener(e -> jogarDeNovo());
            menu.addActionListener(e -> mostrarMenuEscolha());

            JPanel botoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 16));
            botoes.setOpaque(false);
            botoes.add(again);
            botoes.add(menu);
            add(botoes, BorderLayout.SOUTH);
        }

        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            int cx = w / 2, cy = (int) (h * 0.44);
            int r = Math.min(w, h) / 6;

            // Brilho simples atrás da moeda
            g.setColor(new Color(255, 225, 110, 55));
            g.fillOval(cx - r - 18, cy - r - 18, (r + 18) * 2, (r + 18) * 2);

            desenharMoeda(g, cx, cy, r);

            desenharTextoCentralizado(g, "Parabéns, você venceu!", new Font("Serif", Font.BOLD, 38), cx, (int) (h * 0.14), OURO);
            desenharTextoCentralizado(g, "TOKEN PIRATA CONQUISTADO", new Font("Serif", Font.BOLD, 24), cx, cy + r + 52, OURO);
            desenharTextoCentralizado(g, "Tokens Piratas: " + tokens, new Font("SansSerif", Font.BOLD, 18), cx, cy + r + 84, Color.WHITE);
        }
    }

    //  DESENHOS SIMPLES (barcos, fogo, explosão, respingo, moeda)
    static void desenharBarco(Graphics2D g, int tam, int x, int y, int w, int h, boolean afundado) {
        int m = Math.max(3, h / 6);
        int cascoY = y + m;
        int cascoH = h - 2 * m;

        Color corCasco;
        Color corDetalhe;
        if (afundado) {
            corCasco = new Color(65, 55, 55);
            corDetalhe = new Color(110, 85, 80);
        } else {
            switch (tam) {
                case 5: corCasco = new Color(85, 100, 120); corDetalhe = new Color(170, 185, 200); break; // Porta-aviões
                case 4: corCasco = new Color(65, 75, 90);   corDetalhe = new Color(135, 145, 160); break; // Encouraçado
                case 3: corCasco = new Color(75, 105, 88);  corDetalhe = new Color(145, 175, 155); break; // Cruzador
                case 2: corCasco = new Color(125, 90, 65);  corDetalhe = new Color(185, 150, 120); break; // Destroier
                default: corCasco = new Color(65, 92, 60);  corDetalhe = new Color(110, 140, 100); break; // Submarino
            }
        }

        if (tam == 1) {
            // Submarino: oval simples + torre
            g.setColor(corCasco);
            g.fillOval(x + m, cascoY + 2, w - 2 * m, cascoH - 4);
            g.setColor(corDetalhe);
            g.fillRect(x + w / 2 - 4, cascoY - 2, 8, cascoH / 2);
            g.setColor(Color.DARK_GRAY);
            g.drawOval(x + m, cascoY + 2, w - 2 * m, cascoH - 4);
            return;
        }

        // Casco principal (retângulo arredondado + ponta de proa à direita)
        int ponta = Math.min(h / 2, w / 4);
        int corpoW = w - ponta - m;

        g.setColor(corCasco);
        g.fillRoundRect(x + m, cascoY, corpoW, cascoH, 8, 8);
        int[] px = {x + m + corpoW - 4, x + w - m, x + m + corpoW - 4};
        int[] py = {cascoY, y + h / 2, cascoY + cascoH};
        g.fillPolygon(px, py, 3);

        // Detalhe superior distinto por tipo
        g.setColor(corDetalhe);
        if (tam == 5) {
            // Pista do porta-aviões
            g.fillRect(x + m + 4, cascoY + 4, corpoW - 8, cascoH - 8);
            g.setColor(Color.WHITE);
            g.drawLine(x + m + 8, y + h / 2, x + m + corpoW - 10, y + h / 2);
        } else {
            // Cabine central + torres simples
            g.fillRoundRect(x + w / 3, cascoY + 3, w / 4, cascoH - 6, 4, 4);
            if (tam >= 3) {
                g.fillOval(x + w / 6, y + h / 2 - 4, 8, 8);
            }
            if (tam >= 4) {
                g.fillOval(x + (w * 2) / 3, y + h / 2 - 4, 8, 8);
            }
        }

        // Contorno do casco
        g.setColor(new Color(20, 25, 35));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(x + m, cascoY, corpoW, cascoH, 8, 8);
    }

    static void desenharFogo(Graphics2D g, int cx, int cy, int r) {
        g.setColor(new Color(220, 50, 20, 220));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        int r2 = Math.max(3, r * 2 / 3);
        g.setColor(new Color(255, 165, 30, 235));
        g.fillOval(cx - r2, cy - r2, r2 * 2, r2 * 2);
        int r3 = Math.max(2, r / 3);
        g.setColor(new Color(255, 240, 120));
        g.fillOval(cx - r3, cy - r3, r3 * 2, r3 * 2);
    }

    static void desenharExplosao(Graphics2D g, int cx, int cy, int rMax, double p) {
        int alpha = (int) (255 * (1 - p));
        int r = (int) (rMax * (0.3 + 0.7 * p));

        g.setColor(new Color(230, 60, 20, alpha));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);

        int r2 = (int) (r * 0.65);
        g.setColor(new Color(255, 175, 40, alpha));
        g.fillOval(cx - r2, cy - r2, r2 * 2, r2 * 2);

        int r3 = (int) (r * 0.35);
        g.setColor(new Color(255, 250, 190, alpha));
        g.fillOval(cx - r3, cy - r3, r3 * 2, r3 * 2);
    }

    static void desenharRespingo(Graphics2D g, int cx, int cy, int cel, double p) {
        int alpha = (int) (230 * (1 - p));
        int r1 = (int) (cel * 0.45 * p);
        int r2 = (int) (cel * 0.28 * p);

        g.setColor(new Color(255, 255, 255, alpha));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(cx - r1, cy - r1, r1 * 2, r1 * 2);
        g.drawOval(cx - r2, cy - r2, r2 * 2, r2 * 2);
    }

    // Token Pirata simplificado (moeda dourada com caveira básica)
    static void desenharMoeda(Graphics2D g, int cx, int cy, int r) {
        g.setColor(OURO);
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.setColor(OURO_ESC);
        g.setStroke(new BasicStroke(Math.max(2f, r * 0.08f)));
        g.drawOval(cx - r, cy - r, r * 2, r * 2);
        int ri = (int) (r * 0.80);
        g.drawOval(cx - ri, cy - ri, ri * 2, ri * 2);

        // Caveira simples (cabeça + olhos + ossos cruzados)
        Color marrom = new Color(112, 70, 10);
        g.setColor(marrom);
        int off = (int) (r * 0.45);
        g.setStroke(new BasicStroke(Math.max(2f, r * 0.10f)));
        g.drawLine(cx - off, cy - off, cx + off, cy + off);
        g.drawLine(cx - off, cy + off, cx + off, cy - off);

        int cab = (int) (r * 0.65);
        g.fillOval(cx - cab / 2, cy - (int) (r * 0.45), cab, (int) (cab * 0.85));
        g.fillRect(cx - cab / 4, cy + (int) (r * 0.05), cab / 2, (int) (r * 0.25));

        g.setColor(OURO);
        int olho = Math.max(2, r / 6);
        g.fillOval(cx - (int) (r * 0.20), cy - (int) (r * 0.16), olho, olho);
        g.fillOval(cx + (int) (r * 0.08), cy - (int) (r * 0.16), olho, olho);
    }
}