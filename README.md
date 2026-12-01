# 🏴‍☠️ Batalha Naval — Edição Token Pirata

Uma versão estilizada em **Java Swing** do clássico jogo Batalha Naval, com temática pirata inspirada no Fortnite, tabuleiro oceânico interativo, embarcações diferenciadas e recompensa de **Tokens Piratas** a cada vitória.

## 🎮 Modos de Jogo

* **Fácil (6x6):** Tabuleiro 6x6 com 30 tiros disponíveis para destruir a frota inimiga.
* **Difícil (8x8):** Tabuleiro 8x8 com 40 tiros disponíveis e uma frota maior.
* **Contra a Máquina (8x8):** Você posiciona manualmente (ou aleatoriamente) a sua própria frota e enfrenta a inteligência artificial em turnos alternados, ambos com 40 tiros.

## ✨ Funcionalidades

* **Recompensa de Token Pirata:** Ao afundar toda a frota inimiga em qualquer modo, você conquista um **Token Pirata** contabilizado durante a sessão.
* **Estaleiro Interativo:** No modo contra a máquina, visualize os 5 tipos de embarcações (**Porta-aviões**, **Encouraçado**, **Cruzador**, **Destroier** e **Submarino**) antes e durante o posicionamento no tabuleiro.
* **Feedback Visual no Mar:**
  * **Tiro na água:** Animação de respingo seguida pelo clareamento da casa atingida para facilitar a visualização.
  * **Acerto parcial:** Pequena explosão e fogo contínuo na parte atingida do navio.
  * **Barco destruído:** Explosão completa em todas as células da embarcação, revelando o navio afundado.
* **Navegação Rápida:** Opções para **voltar ao menu** ou **reiniciar a partida** a qualquer momento.

## 🕹️ Como Jogar

1. Escolha um dos modos de jogo no menu principal.
2. Caso jogue **Contra a Máquina**:
   * Selecione o modelo do barco no painel lateral e clique em uma casa vazia do tabuleiro (os navios são posicionados na horizontal, da esquerda para a direita).
   * Clique sobre um barco já posicionado para removê-lo ou use o botão **Posicionar aleatório**.
   * Clique em **Começar** quando toda a frota estiver no mar.
3. Clique nas casas do **Campo do Inimigo** para disparar seus tiros até afundar todos os barcos adversários antes que a munição acabe.

## 🖼️ Resultado Final (Telas do Jogo)

### Menu Principal
![Menu Principal](Assets/resultadoFinal_print1.png)

### Tabuleiro de Batalha (Modo Fácil 6x6)
![Campo de Batalha](Assets/resultadoFinal_print2.png)

### Posicionamento da Frota (Contra a Máquina)
![Posicionamento da Frota](Assets/resultadoFinal_print3.png)

### Tela de Vitória e Recompensa
![Tela de Vitória](Assets/resultadoFinal_print4.png)

> **Nota:** O projeto não utiliza dependências externas nem salva arquivos em disco; o progresso dos Tokens Piratas é mantido enquanto a janela estiver aberta.
