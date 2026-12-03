import java.awt.*;
import java.nio.file.attribute.AclEntryType;
import java.util.*;
import javax.swing.*;

public class V2_IA {
    static int tiro;
    static int tiroM;
    static int acertos = 0;
    static int acertosM = 0;
    static int totalPartes;
    static int Tlinha;
    static int Tcoluna;
    static int[][] tabuleiro;
    static JButton[][] botoesBarco;
    static int[][] tabuleiroUsuario;
    static JButton[][] botoesPosicicao;

    static boolean acertou = false;
    static int lembrancaL;
    static int lembrancaC;
    static JPanel painelAtaque;

    // ===== Estado da fase de posicionamento =====
    // restantes[i] = quantos barcos de tamanho (5 - i) ainda faltam posicionar
    static int[] restantes;
    static int totalBarcos;          // total de barcos da frota
    static int selecionado = -1;     // índice do tipo de barco escolhido (-1 = nenhum)
    static int proximoId = 1;        // cada barco posicionado recebe um id único
    static JButton[] btnsTamanho;
    static JButton btnComecar;
    static JLabel lblContagem;

    static JFrame janela = new JFrame("Batalha Naval");

    static void fimDeJogo(boolean venceu) {
        String msg = venceu ? "Parabéns, você venceu!" : "Fim de jogo, você perdeu!";
        JOptionPane.showMessageDialog(janela, msg);
        mostrarMenuEscolha();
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
        janela.setSize(500, 400);
        janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        mostrarMenuEscolha();

        janela.setVisible(true);
    }

    public static void mostrarMenuEscolha() {
        JPanel painelMenu = new JPanel();
        JButton btnPequeno = new JButton("Fácil (6x6)");
        JButton btnGrande = new JButton("Difícil (8x8)");
        JButton btnSecreto = new JButton("Opção Secreta");

        btnPequeno.addActionListener(e -> configurarCampoBatalha(6, 6, 30, new int[]{1, 1, 1, 2, 4},0));
        btnGrande.addActionListener(e -> configurarCampoBatalha(8, 8, 40, new int[]{1, 2, 2, 2, 6},0));
        // Antes você tinha dois listeners no btnGrande (os dois rodavam). Agora a tela de
        // posicionamento está no botão secreto. Troque aqui se quiser outro botão.
        btnSecreto.addActionListener(e -> configurarMeuCampoBatalha(8, 8, 40, new int[]{1, 2, 2, 2, 6}));

        painelMenu.add(btnPequeno);
        painelMenu.add(btnGrande);
        painelMenu.add(btnSecreto);

        janela.setContentPane(painelMenu);
        janela.setSize(500, 400);
        janela.revalidate();
        janela.repaint();
    }

    public static void configurarCampoBatalha(int linha, int coluna, int tiros, int[] quantidades, int sc) {
        Tlinha = linha;
        Tcoluna = coluna;
        tiro = tiros;
        acertos = 0;
        totalPartes = calcularTotalPartes(quantidades);

        tabuleiro = new int[Tlinha][Tcoluna];
        botoesBarco = new JButton[Tlinha][Tcoluna];

        posicionarBarcos(quantidades);

        painelAtaque = criarPainelCampoBatalha(sc);
        janela.setContentPane(painelAtaque);
        janela.revalidate();
    }

    public static void posicionarBarcos(int[] quantidades) {
        Random rand = new Random();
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
                        for (int d = 0; d <= tamanhoBarco - 1; d++) {
                            tabuleiro[rlinha][rcoluna + d] = tamanhoBarco + 1;
                        }
                        quant++;
                    }
                }
            }
        }
    }

    public static JPanel criarPainelCampoBatalha(int sc) {
        JPanel painelCampo = new JPanel(new GridLayout(Tlinha, Tcoluna));

        for (int i = 0; i < Tlinha; i++) {
            for (int j = 0; j < Tcoluna; j++) {

                botoesBarco[i][j] = new JButton();
                botoesBarco[i][j].setBackground(Color.BLUE);

                final int linha = i;
                final int coluna = j;

                botoesBarco[i][j].addActionListener(e -> verificarTiros(linha, coluna, sc));

                painelCampo.add(botoesBarco[i][j]);
            }
        }
        return painelCampo;
    }

    public static void verificarTiros(int linha, int coluna, int sc) {
        JButton b = botoesBarco[linha][coluna];
        b.setEnabled(false);
        tiro--;
        int tipo = tabuleiro[linha][coluna];

        if (tipo == 0) {
            b.setBackground(Color.CYAN);
            
        } else {
            acertos++;
            b.setBackground(Color.RED);
        
        }
        atualizarTitulo();

        if (acertos == totalPartes) {
            fimDeJogo(true);
            return ;
        } else if (tiro == 0) {
            fimDeJogo(false);
            return ;
        }
        if(sc==1){
                alternarCampo(true);
        }
    }

    public static void atualizarTitulo() {
        janela.setTitle("Batalha Naval - Tiros restantes: " + tiro + " - Acertos: " + acertos + "/" + totalPartes);
    }

    // =====================================================================
    //                    POSICIONAMENTO DOS BARCOS DO USUÁRIO
    // =====================================================================

    public static void configurarMeuCampoBatalha(int linha, int coluna, int tiros, int[] quantidades) {
        Tlinha = linha;
        Tcoluna = coluna;
        tiro = tiros;
        acertos = 0;

        tabuleiroUsuario = new int[Tlinha][Tcoluna];
        botoesPosicicao = new JButton[Tlinha][Tcoluna];

        JPanel painelPosicao = criarPaineldePosicao(quantidades);

        janela.setContentPane(painelPosicao);
        janela.setSize(750, 520);
        janela.revalidate();
        janela.repaint();
    }

    public static JPanel criarPaineldePosicao(int[] quantidades) {
        // Estado inicial: todos os barcos ainda faltam ser posicionados
        restantes = quantidades.clone();
        totalBarcos = 0;
        for (int q : restantes) totalBarcos += q;
        proximoId = 1;
        selecionado = -1;

        JPanel raiz = new JPanel(new BorderLayout(8, 8));

        // ---- Instruções (topo) ----
        JLabel instrucoes = new JLabel("<html>"
                + "1) Escolha o tamanho do barco no painel da direita.<br>"
                + "2) Clique numa casa vazia: o barco começa ali e segue para a <b>direita</b>.<br>"
                + "3) Para <b>remover</b> um barco, clique em qualquer parte dele.<br>"
                + "4) O botão \"Começar\" só libera quando todos os barcos estiverem posicionados."
                + "</html>");
        instrucoes.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
        raiz.add(instrucoes, BorderLayout.NORTH);

        // ---- Tabuleiro (centro) ----
        JPanel grade = new JPanel(new GridLayout(Tlinha, Tcoluna));
        for (int i = 0; i < Tlinha; i++) {
            for (int j = 0; j < Tcoluna; j++) {
                JButton b = new JButton();   // <- antes ficava null (era a causa do erro)
                b.setBackground(Color.BLUE);
                b.setOpaque(true);
                botoesPosicicao[i][j] = b;

                final int linha = i;
                final int coluna = j;
                // UM único listener por casa; ele decide se coloca ou remove
                b.addActionListener(e -> cliqueNaCasa(linha, coluna));

                grade.add(b);
            }
        }
        raiz.add(grade, BorderLayout.CENTER);

        // ---- Painel lateral (direita): escolha do barco, contagem e Começar ----
        JPanel lateral = new JPanel();
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        lateral.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        btnsTamanho = new JButton[restantes.length];
        for (int i = 0; i < restantes.length; i++) {
            final int idx = i;
            btnsTamanho[i] = new JButton();
            btnsTamanho[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            btnsTamanho[i].addActionListener(e -> {
                selecionado = idx;
                atualizarPainelPosicao();
            });
            lateral.add(btnsTamanho[i]);
            lateral.add(Box.createVerticalStrut(6));
        }

        lblContagem = new JLabel();
        lblContagem.setAlignmentX(Component.LEFT_ALIGNMENT);
        lateral.add(Box.createVerticalStrut(10));
        lateral.add(lblContagem);
        lateral.add(Box.createVerticalStrut(10));

        btnComecar = new JButton("Começar");
        btnComecar.setEnabled(false);
        btnComecar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnComecar.addActionListener(e -> iniciarJogoComMeuCampo());
        lateral.add(btnComecar);

        raiz.add(lateral, BorderLayout.EAST);

        atualizarPainelPosicao();
        return raiz;
    }

    // Decide o que fazer ao clicar numa casa: remover (se tem barco) ou colocar (se vazia)
    static void cliqueNaCasa(int linha, int coluna) {
        int id = tabuleiroUsuario[linha][coluna];
        if (id != 0) {
            removerBarco(id);
        } else {
            colocarBarco(linha, coluna);
        }
        atualizarPainelPosicao();
    }

    static void colocarBarco(int linha, int coluna) {
        if (selecionado == -1) {
            JOptionPane.showMessageDialog(janela,
                    "Todos os barcos já foram posicionados. Remova um barco para mudar de lugar.",
                    "AVISO", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int tamanho = 5 - selecionado;

        // Cabe no tabuleiro? (evita ArrayIndexOutOfBounds)
        if (coluna + tamanho > Tcoluna) {
            JOptionPane.showMessageDialog(janela,
                    "O barco não cabe aqui, ele passaria da borda do tabuleiro.",
                    "AVISO", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Todas as casas estão livres?
        for (int j = 0; j < tamanho; j++) {
            if (tabuleiroUsuario[linha][coluna + j] != 0) {
                JOptionPane.showMessageDialog(janela,
                        "Neste local é impossível posicionar este barco (já existe outro barco).",
                        "AVISO", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
        }

        // Posiciona: todas as casas do barco recebem o mesmo id único
        int id = proximoId++;
        for (int j = 0; j < tamanho; j++) {
            tabuleiroUsuario[linha][coluna + j] = id;
            botoesPosicicao[linha][coluna + j].setBackground(Color.DARK_GRAY);
        }
        restantes[selecionado]--;
    }

    static void removerBarco(int id) {
        int tamanho = 0;
        // Apaga todas as casas com esse id e conta quantas eram (= tamanho do barco)
        for (int i = 0; i < Tlinha; i++) {
            for (int j = 0; j < Tcoluna; j++) {
                if (tabuleiroUsuario[i][j] == id) {
                    tabuleiroUsuario[i][j] = 0;
                    botoesPosicicao[i][j].setBackground(Color.BLUE);
                    tamanho++;
                }
            }
        }
        if (tamanho > 0) {
            restantes[5 - tamanho]++;   // devolve o barco ao "estoque"
        }
    }

    // Atualiza textos, contagem, seleção e o botão Começar
    static void atualizarPainelPosicao() {
        // Se o tipo selecionado acabou (ou nenhum foi escolhido), escolhe o próximo com estoque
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
            String marca = (i == selecionado) ? "► " : "";
            btnsTamanho[i].setText(marca + "Tamanho " + (5 - i) + "  (restam " + restantes[i] + ")");
            btnsTamanho[i].setEnabled(restantes[i] > 0);
        }

        int posicionados = totalBarcos - faltam;
        lblContagem.setText("Posicionados: " + posicionados + " / " + totalBarcos);
        btnComecar.setEnabled(faltam == 0);
    }

    static void iniciarJogoComMeuCampo() {
        acertosM = 0;
        acertou = false;
        tiroM = 40;
        configurarCampoBatalha(8, 8, 40, new int[]{1, 2, 2, 2, 6}, 1);
    }

    static void alternarCampo(boolean vezDoInimigo) {
    JPanel raiz = new JPanel(new BorderLayout());
 
    // ---- Topo: dois botões lado a lado ----
    JPanel topo = new JPanel(new GridLayout(1, 2));
 
    JButton btnVez = new JButton("Vez do inimigo");
    JButton btnSuaVez = new JButton("Sua vez");
 
    btnVez.setEnabled(vezDoInimigo);       // só um dos dois fica ativo por vez
    btnSuaVez.setEnabled(!vezDoInimigo);
 
    btnVez.addActionListener(e -> ataque());
    btnSuaVez.addActionListener(e -> {
        janela.setContentPane(painelAtaque);   // volta ao campo do inimigo, com seus tiros preservados
        janela.revalidate();
        janela.repaint();
    });
 
    topo.add(btnVez);
    topo.add(btnSuaVez);
    raiz.add(topo, BorderLayout.NORTH);
 
    // ---- Centro: o seu campo, somente leitura ----
    JPanel grade = new JPanel(new GridLayout(Tlinha, Tcoluna));
    for (int i = 0; i < Tlinha; i++) {
        for (int j = 0; j < Tcoluna; j++) {
            JButton b = new JButton();
            b.setOpaque(true);
 
            int valor = tabuleiroUsuario[i][j];
            if (valor == 0) {
                b.setBackground(Color.BLUE);        // água
            } else if (valor == -1) {
                b.setBackground(Color.RED);         // barco atingido
            } else if (valor == -2) {
                b.setBackground(Color.CYAN);        // tiro na água
            } else {
                b.setBackground(Color.DARK_GRAY);   // barco intacto
            }
 
            b.setEnabled(false);          // sem listener e desabilitado: não dá para mexer
            botoesPosicicao[i][j] = b;
            grade.add(b);
        }
    }
    raiz.add(grade, BorderLayout.CENTER);
 
    // ---- Mostra na janela (sem isso nada aparece) ----
    janela.setContentPane(raiz);
    janela.revalidate();
    janela.repaint();
}
 

    static void ataque(){
     Random alt = new Random();
    tiroM--;
    boolean atirou = false;  
    
    int nc;
    if (acertou) {
        int tentativas = 0;
 
        while (tentativas < 10) {   
            tentativas++;
            boolean v = alt.nextBoolean();
            if (v) {
                nc=lembrancaC+1;
            }else{
                nc=lembrancaC-1;
            }
 
            if (nc < 0 || nc >= Tcoluna) continue;
 
            int alvo = tabuleiroUsuario[lembrancaL][nc];
 
            if (alvo < 0) continue;
 
            
            if (alvo == 0) {
                tabuleiroUsuario[lembrancaL][nc] = -2;   
                acertou = false;
            } else {
                tabuleiroUsuario[lembrancaL][nc] = -1;   
                acertosM++;
                lembrancaC = nc;                         
                acertou = true;
            }
            atirou = true;
            break;
        }
 
    
        if (!atirou) {
            acertou = false;
        }
    }
 
    if (!atirou) {
        while (true) {
            int rlinha = alt.nextInt(Tlinha);
            int rcoluna = alt.nextInt(Tcoluna);
            int tipo = tabuleiroUsuario[rlinha][rcoluna];
 
            if (tipo < 0) continue;   
 
            if (tipo == 0) {
                tabuleiroUsuario[rlinha][rcoluna] = -2;   
                acertou = false;
            } else {
                tabuleiroUsuario[rlinha][rcoluna] = -1;   
                acertosM++;
                lembrancaL = rlinha;                     
                lembrancaC = rcoluna;
                acertou = true;
            }
            atirou = true;
            break;
        }
    }
 
    // ---------- FIM DE JOGO ----------
    if (acertosM == totalPartes) {
        fimDeJogo(false);  
        return ;
    } else if (tiroM == 0) {
        fimDeJogo(true);  
        return;  
    }

    if(atirou){
       alternarCampo(false);
    }
}
   
}
