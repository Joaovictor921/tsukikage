# Tsukikage: Katanas Lendárias

![Tsukikage](docs/banner.png)

Addon para **Epic Fight** (NeoForge **1.21.1**) com 32 katanas lendárias em 3D e 16 armaduras samurai, combos com animações no estilo do sistema de postura do Vanguard, efeitos visuais próprios (sem partículas vanilla) e uma **ultimate** cinematográfica para cada katana.

| Katana | Habilidade inata | Ultimate (tecla **V**) |
|---|---|---|
| Sol Dourado | Portão Dourado | Julgamento do Rei Dourado |
| Lua Rubra | Lua Crescente Rubra | Lua de Sangue |
| Tempestade | Mil Cortes da Tempestade | Ira do Trovão |
| Eclipse do Vazio | Eclipse do Vazio | Colapso Estelar |

## Controles
| Tecla | Ação |
|---|---|
| X | Dash |
| G | Fuga de emergência |
| F6 | Pular ou repetir o treino |
| M | Terceiro poder da Tenma |
| Z, H, J, I, K | Poderes do conjunto de armadura |
| B | Poder 1 |
| N | Poder 2 |
| V | Ultimate: com a barra cheia você sobe no ar e tem 8s para escolher o alvo; clique esquerdo (ou V) solta. Sem dano de queda depois. |

Os botões aparecem no canto inferior esquerdo (estilo Vanguard), com recarga e tecla. Funciona junto com o mod Vanguard.

## Requisitos
- Minecraft 1.21.1 + NeoForge 21.1.268 ou superior da série 21.1
- Epic Fight 21.17+ (NeoForge 1.21.1)

## Como usar
- Habilidade inata: segure o clique esquerdo no modo de batalha do Epic Fight (tecla R).
- Ultimate: a barra acima da hotbar enche ao acertar inimigos; aperte **V** quando estiver cheia (no criativo está sempre disponível).

## Compilar
Coloque em `libs/` os jars `epicfight.jar` (Epic Fight 21.17.3.1) e `godwand.jar` (God Wand 1.8.4, só para compilar a integração opcional) e rode `./gradlew build`. Opcionalmente `libs/vanguard.jar` para testar junto com o Vanguard.

### Distribuição 2.2.1

Para preservar os efeitos e sons que só existem no binário, baixe também [o JAR oficial da 2.2.0](https://github.com/Joaovictor921/tsukikage/releases/download/v2.2.0/tsukikage-2.2.0.jar) em `libs/tsukikage-2.2.0.jar`. Com JDK 21 e Python 3.9 ou superior, rode `./gradlew releaseClasspath` e depois `python tools/release221.py`. O arquivo de distribuição fica em `build/libs/tsukikage-2.2.1.jar`.

## Integração opcional com God Wand
Se o mod **God Wand** (de HyIsNoob) estiver instalado, as ultimates passam a usar as habilidades dele pela API pública (código MIT):
- Sol Dourado → **Sword Rain**
- Eclipse do Vazio → **Supernova** (destrói terreno; pode ser desligado na config do God Wand)
- Lua Rubra → **Fuga**

As poses de conjuração foram adaptadas das animações do *God Wand: Animation & Camera Compat* (MIT). Nenhum asset do God Wand é distribuído neste mod. Sem o God Wand, as katanas usam as ultimates próprias.

## Novas katanas (0.7.0)
- **Katana Glacial**: Lança de Gelo (B), Nova Congelante (N), ultimate Era Glacial.
- **Katana Infernal**: Bola de Fogo (B), Roda de Chamas (N), ultimate Chuva de Meteoros.
- **Katana do Portão Silencioso**: Disparo do Portão (B), Passo Silencioso (N), ultimate Portão Silencioso (do God Wand quando instalado; versão própria sem ele).

## Como forjar (0.9.0)
Cada katana tem seu próprio jeito de criar. Quanto mais forte, mais difícil:

| Nível | Katanas | Sem Vanguard | Com Vanguard |
|---|---|---|---|
| ★ | Tempestade, Glacial, Infernal, Vento, Maré | Bancada (receita própria) | Bancada com Lingote de Celestita e Lingote de Astralita |
| ★★ | Rubra ← Infernal, Terremoto ← Tempestade, Titã ← Vento, Domínio ← Maré, Portão Silencioso ← Glacial | Mesa de Ferraria: Molde de Melhoria de Netherite + katana ★ + item raro | Forja Astral: katana ★ + Barra de Astralita + catalisador do Vanguard |
| ★★★ | Sol Dourado ← Portão, Vazio ← Rubra, Púrpura ← Domínio, Atômica ← Titã, Singularidade ← Terremoto | Mesa de Ferraria: Núcleo Lendário + katana ★★ + item lendário | Forja Astral: katana ★★ + Núcleo Lendário + item de chefe do Vanguard |

O **Núcleo Lendário** é feito com 4 lingotes de netherite, 4 blocos de diamante e 1 estrela do Nether. Todas as receitas estão no livro guia que você recebe ao entrar no mundo.

## Ataques únicos
Cada katana tem sua própria ordem de combo, sua própria habilidade inata (segurar o clique) e um efeito próprio em cada golpe (ex.: Rubra rouba vida, Glacial congela, Infernal incendeia, Vento arremessa, Titã atravessa armadura).

## Novas katanas (0.8.0)
- **Katana da Singularidade**: Poço Gravitacional (B), Esmagamento (N), ultimate Singularidade (do God Wand).
- **Katana do Terremoto**: Espinhos de Pedra (B), Terremoto (N), ultimate Perfuração da Terra (do God Wand).
- **Katana do Domínio**: Rajada de Blocos (B), Escudo de Pedra (N), ultimate Domínio dos Blocos (do God Wand).

Sem o God Wand, as três usam versões próprias da ultimate.

## Novas katanas (0.9.0)
- **Katana do Vento**: Rajada Cortante (B), Corrente Ascendente (N), ultimate Tufão.
- **Katana da Maré**: Jato d'Água (B), Maré Curativa (N), ultimate Maremoto.
- **Katana do Titã**: Rocha Arremessada (B), Pisada do Titã (N), ultimate Canhão de Pedra (do God Wand; versão própria sem ele).

## Novidades da 1.0.0
- **Novas katanas**: **Sombras** (★★: Golpe Sombrio, Manto Sombrio, ultimate Noite Eterna), **Floresta** (★: Raízes, Florescer, ultimate Fúria da Floresta, que faz nascer uma árvore gigante) e **Dragão** (★★★: Sopro do Dragão, Asas do Dragão, ultimate Fúria do Dragão).
- **Ultimates únicas**: Vento (Tufão), Maré (Maremoto), Titã (Canhão do Titã) e as versões próprias de Singularidade, Terremoto e Domínio foram refeitas, cada uma com animação e efeitos próprios. As ultimates próprias antigas ficaram mais fortes.
- **Destruição de terreno**: poderes e ultimates abrem crateras, arrancam blocos, congelam (Glacial), queimam (Infernal/Dragão) ou cobrem de musgo (Floresta). Segue a regra `mobGriefing`; baús e blocos com conteúdo nunca são destruídos.
- **Fuga (God Wand)**: o personagem fala o "Fuga" inteiro carregando o arco; depois aparece a mira e o clique esquerdo solta a flecha onde você mirar.

## Novidades da 1.1.0
- **Novas katanas**: **Cristal** (★: Lanças de Cristal, Prisma, ultimate Catedral de Cristal), **Veneno** (★★: Poça Tóxica, Bote da Serpente, ultimate Hidra Venenosa) e **Lunar** (★★★: Feixe Lunar, Eclipse Lunar, ultimate Queda da Lua).
- **Katana do Dragão**: na ultimate um dragão de verdade voa em círculo sobre o alvo cuspindo bolas de fogo.
- **Fuga**: a explosão agora aparece sempre (a flecha cai a no máximo 90 blocos) e o efeito de carga não some mais.

## Novidades da 1.2.0
- **Ultimates literais**: a **lua de verdade** (3D, com crateras) cai do céu na Lunar, com uma explosão gigante e ondas de choque; uma **onda de tsunami** atravessa o campo na Maré; um **tornado** enorme arranca blocos e inimigos no Vento; **meteoros de rocha em brasa** caem na Infernal; a Titã arremessa uma **rocha gigante**; nascem **espinhos de gelo** reais na Glacial e de **ametista** na Cristal.

## Novidades da 1.3.0
- **Câmera de cinema em todas as ultimates**: close do portador, planos próprios de cada katana (a Lua começa no espaço e a câmera desce atrás dela) e um plano aberto do impacto. Shift pula a cena.
- **Gráficos realistas**: Lua com crateras, explosões volumétricas com **nuvem de cogumelo** (★★★), tsunami, tornado, buraco negro com disco de acreção, hidra, nuvens de tempestade, gelo e cristais. Todas as texturas são próprias.
- **Destruição pelas estrelas**: ★ cratera pequena (raio 6), ★★ média (17), ★★★ gigante (44) e a Lua com raio 60, com borda de terra, chão derretido e floresta arrasada. Respeita a regra `mobGriefing`.
- **Queda da Lua** mais rápida (impacto em 4,6 s).
- **Funciona na Ilha Astral do Vanguard**, inclusive com shaders: os efeitos do God Wand sumiam atrás do céu da ilha e agora aparecem. A torre protegida e o portal de volta não são destruídos.
- **Com God Wand**, Singularidade, Terremoto, Domínio e Titã fazem a cena completa e disparam o poder do God Wand junto.

## Novidades da 1.4.0
- **Nove armaduras samurai** em 3D, com kabuto, máscara e placas próprias. Vista as 4 peças para ganhar os poderes, cada um com animação, som e recarga próprios:

| Armadura | Poderes (Z, H, J, I) e recarga | Passivo |
|---|---|---|
| ★ da Andorinha | Voo da Andorinha (10 s), Corte Rasante (2 s) | Sem dano de queda |
| ★ da Névoa | Passo da Névoa (1,5 s), Invisibilidade (25 s) | Velocidade |
| ★ da Tartaruga | Casco Eterno (3,5 s), Casco Giratório (6 s) | Resistência |
| ★★ do Tengu | Asas do Corvo (14 s), Rajada de Penas (4 s), Vendaval (7 s) | Sem dano de queda, salto maior |
| ★★ do Oni | Martelo do Oni (9 s), Grito de Guerra (18 s), Punho de Fogo (3 s) | Imune a fogo, Força |
| ★★ da Kitsune | Fogo de Raposa (1,5 s), Nove Chamas (9 s), Ilusões (20 s) | Velocidade II, visão noturna |
| ★★★ de Ryujin | Ascensão do Dragão (22 s), Sopro de Ryujin (14 s), Tempestade do Dragão (15 s), Escamas do Mar (16 s) | Respira na água, sem dano de queda, Força |
| ★★★ de Tsukuyomi | Passo da Lua (1,5 s), Tempo Parado (30 s), Lâminas da Lua (6 s), Voltar no Tempo (25 s) | Visão noturna; à noite, Força II e Regeneração |
| ★★★ do Shogun | Espectro do Shogun (14 s), Guarda do Espectro (18 s), Investida Imperial (5,5 s), Chuva de Lâminas (13 s) | Força II, Resistência |

- **Como forjar**: ★ na bancada (peça de diamante + 8 materiais), ★★ na ferraria (molde de netherite + peça ★ + material) e ★★★ na ferraria (Núcleo Lendário + peça ★★ + material). As receitas estão no livro-guia.
- **Bainha**: a katana fica guardada no quadril. O primeiro golpe é um saque direto da bainha; uns 5 segundos depois da luta ela volta para a bainha com uma animação própria. A espada também aparece na cintura quando você segura outro item.
- **Postura samurai** nova parado, andando e correndo.
- **Lunar**: se for dia, o céu escurece só durante a cena, e a lua sai do lugar onde a lua do jogo está. Depois o dia volta.
- **Singularidade**: a ultimate virou **Gravidade Invertida** (o chão se solta, flutua e desaba). Ela era igual ao buraco negro do Vazio.
- **33 sons novos**, criados para o mod, nos golpes, poderes e ultimates.


## Novidades da 1.4.1
- Corrigido: com shader ligado, as asas do Tengu não apareciam durante o voo. As asas da Andorinha também ficaram mais firmes.

## Novidades da 1.5.0
- **Katanas mais fortes**: ★ +5, ★★ +7 e ★★★ +10 de dano. Poderes e ultimates crescem junto, porque usam o dano da katana
- **Armaduras protegem mais**: mais pontos de armadura, e cada peça corta uma parte de todo golpe (★ 4,5%, ★★ 6,5%, ★★★ 9%)
- **Invisibilidade de verdade**: nenhum mob enxerga, ouve ou persegue você, nem os chefes do Vanguard. Quem estava atacando perde o alvo na hora. Vale para a armadura da Névoa e para a katana das Sombras
- **Ultimate do Sol refeita**: as espadas caem sem parar no alvo escolhido, um sol nasce sobre ele, cresce e despenca. Passou de 23 para 12 segundos, sem momentos vazios
- **Ultimate da Lua corrigida**: a lua sai do céu e cresce sem parar até tocar o chão. Não some mais, não é coberta pelo fogo e não deixa um anel no céu
- **Sons novos**: 36 sons refeitos ou criados, e todas as ultimates ganharam trilha própria (terremoto, incêndio, nevasca, eletricidade, coração no escuro...)

## Novidades da 1.6.0
- **Quatro katanas novas**, com modelo, bainha, animações, poderes e ultimate próprios:

| Katana | B | N | Habilidade inata | Ultimate | Efeito próprio |
|---|---|---|---|---|---|
| ★ Sakura | Rio de pétalas cortantes | Véu de flores (cega, cura e acelera) | Valsa das Pétalas | Mil Cerejeiras | 30% de chance de um corte extra |
| ★★ Sino do Templo | Ondas de som | Badalada que paralisa e protege | Badalada do Templo | Cento e Oito Badaladas | O 4º golpe badala em área |
| ★★★ Fênix | Sete penas em chamas | Asas da Fênix (salta, cura e queima) | Mergulho da Fênix | Renascer da Fênix | Uma vez a cada 3 min, um golpe fatal te faz renascer |
| ★★★ Senhor do Tempo | Para o tempo na mira e corta tudo de uma vez | Volta 4 s no tempo, com a vida que você tinha | Ponteiro dos Segundos | Juízo das Horas | Golpes lentos, com eco |

- **Receitas**: Sakura na bancada (muda de cerejeira, bloco de diamante, pétalas rosas e vara de breeze); Sino ← Sakura + sino; Fênix ← Sino + Totem da Imortalidade; Senhor do Tempo ← Sino + relógio. As duas ★★★ pedem o Núcleo Lendário.
- **Sons mais realistas**: saque, bainha, cortes, passos, tecido, rugidos e asas foram refeitos, e cada som agora toca junto com gravações reais que o Minecraft e o Epic Fight já trazem (nenhum arquivo deles é copiado). Os bipes do Minecraft saíram dos poderes.
- **Mais força**: o bônus de dano das katanas passou para ★ +9, ★★ +14 e ★★★ +20, e cada peça de armadura corta 7%, 9,5% ou 12,5% de todo golpe.
- Corrigido: em alguns poderes (Vento, Maré, Lunar) e habilidades inatas (Infernal, Maré, Dragão, Veneno, Lunar) o corte saía invisível ou gigante.

## Novidades da 2.2.1

- **Treino em oito etapas.** Na primeira entrada no mundo, pratique com dois guerreiros. As instruções aparecem na tela durante o jogo, sem pausa nem mensagens no chat. Use **F6** para pular ou repetir.
- **Combos mais curtos.** Chefes e subchefes fazem de três a quatro cortes e esperam pelo menos dois segundos após o último corte antes de escolher o próximo ataque. Os golpes especiais e as lâminas que caem causam 28% menos dano base. A dificuldade do mundo continua como você escolheu.
- **Fuga com G.** Escape de um combo ou recue diante de um inimigo do templo a até dez blocos, mesmo sem katana. A fuga dá um segundo de invulnerabilidade e três segundos de proteção contra novos combos. A recarga padrão de 15 segundos é compartilhada com a fuga da katana.
- **Painel de poderes.** Novos ícones mostram as técnicas disponíveis, as teclas configuradas e o tempo de recarga.

Use **Minecraft 1.21.1**, **NeoForge 21.1.268 ou superior da série 21.1** e **Epic Fight 21.17.0 ou superior para 1.21.1**. O God Wand é opcional. Substitua o JAR antigo pelo novo. Em multiplayer, atualize o servidor e os clientes juntos.

## Novidades da 2.2.0
- **Armaduras pesadas**, feitas para aguentar golpes (mais defesa, resistência, proteção própria e não são empurradas): **Tate** ★ (escudo), **Tetsu** ★★ (ferro negro) e **Kongō** ★★★ (diamante).
- **Susanoo ★★★★**, a armadura do deus da tempestade, com **5 poderes** (o 5º na tecla **K**): voo, gigante espectral, Kusanagi, égide do céu e fúria da tempestade.
- **Tenma** ganhou um 3º poder na tecla **M**: a Lua Negra do Rei Demônio.
- **Parry perfeito**: aperte defender um instante antes do golpe; ele é anulado, o inimigo fica aberto por 2 s e você contra-ataca com um iai. O botão de defender agora aparece na tela.
- **Árvore do Samurai** (tecla **U**): lutar dá experiência e níveis; cada nível dá um ponto para os caminhos da Espada, Defesa, Velocidade e Espírito.
- **Clima de batalha**: na luta contra um senhor cai chuva com pétalas e raios; no golpe final o mundo fica em câmera lenta.
- **Quimonos e hakamas**: roupas sem armadura (hachimaki, quimono, hakama e zori) em quatro cores.
- **Vilas japonesas** nas terras dos templos: praça com cerejeira, casas, santuário e a forja do **ferreiro**, que vende itens de forja e amola a Katana do Andarilho por esmeraldas. Os aldeões usam quimono.

## Novidades da 2.1.0
- **Combos de luta no botão esquerdo**: cada katana encadeia 11 golpes diferentes, misturando os cortes dela com um dos cinco estilos de luta (Iaido, Tempestade, Montanha, Dança e Fúria). Pare de atacar e a sequência recomeça; o ataque correndo e o ataque no ar também seguem o estilo.
- **Combos como nos jogos de luta**: agachado + clique abre a sequência rápida (7 golpes curtos e estocadas); para trás + clique abre a sequência pesada (4 golpes fortes que terminam no corte vertical).
- **Golpe fantasma**: a finalização de cada sequência é repetida por uma lâmina espectral da cor da katana, com um segundo corte.
- **Ritmo**: no meio de uma sequência, espere um instante (0,6 a 1,5 s) e clique de novo: sai um saque iai seguido de um corte fantasma em X.
- **Lançar e seguir no ar**: o 3º golpe da sequência pesada joga os inimigos para o alto e você salta atrás deles; cada clique no ar vira um corte aéreo (até 3).
- **Cancelar com o dash**: o dash interrompe qualquer golpe, e usado assim volta em 1 s em vez de 2,5 s.
- **Preso no combo**: quem é lançado ou apanha no ar fica preso, com uma reação diferente a cada golpe (recua, dobra, gira, rola, rodopia no ar ou cai estendido) e não consegue revidar; o mergulho final crava o inimigo no chão. Vale para chefes e guardiões, por pouco tempo.
- **Combo aéreo**: depois de lançar, até 5 golpes no ar (o corte aéreo do estilo, três cortes diferentes e um mergulho), você e o inimigo flutuando juntos.
- **Os golpes dos chefes e servos também prendem o jogador.** Para sair, aperte o dash: é a **fuga** da katana, que funciona como o poder dela (teleporte, explosão, prender os atacantes ou salto) e volta em 2 minutos. Os chefes têm a fuga do elemento deles.
- **Mais realismo**: sons de corte e impacto próprios para cada katana, gritos dos chefes, animações dos poderes e das armaduras refinadas, novos efeitos de fumaça e vapor.
- **O lançador só sobe quem o golpe acerta**, não quem só está perto.
- **Katana do Andarilho com 4 técnicas**: uma básica (★-★★) no **B**, duas intermediárias (★★★-★★★★) no **N** e no **M** (tecla nova), e um ultimate (★★★★★) no **V**, que usa a carga do ultimate. Junte o pergaminho com a katana na bancada; uma técnica só troca por outra de tantas estrelas ou mais.
- **10 técnicas novas**: Corte da Andorinha, Racha-Elmo, Tempestade de Pétalas, Lâmina de Gelo, Corrente Relâmpago, Clones de Sombra, Cem Cortes, Anéis da Lua e os ultimates Dez Mil Lâminas e Ira do Dragão.
- **Amoladores**: blocos para afiar a Katana do Andarilho até **50 de dano**. Clique com a katana no amolador; cada afiação gasta 1 material.

| Amolador | Afiação | Material |
|---|---|---|
| Pedra | 1-5 | sílex |
| Ferro | 6-10 | lingote de ferro |
| Tamahagane | 11-15 | lingote de tamahagane |
| Diamante | 16-20 | diamante |
| Hihiirokane | 21-25 | lingote de hihiirokane |

- **Minérios novos**: **Satetsu** (areia de ferro, comum, derrete em lingote de Tamahagane) e **Hihiirokane** (raro, bem fundo, brilha vermelho). Os dois aparecem mais nas terras dos templos e servem para amoladores, blocos, a Katana do Andarilho e o Núcleo Lendário.
- **Terras enormes**: as seis terras dos templos agora são regiões grandes (900 a 1600 blocos), longe umas das outras, e **cada terra tem um só templo**, no coração dela.
- **Templos maiores** (93 x 153 blocos) com **escadaria** do portão até o chão (para cima ou para baixo) e um **pagode de quatro andares**: servos nos dois primeiros, os baús bons e um guardião no **penúltimo**, e no topo o **salão do senhor**, aberto e alto, com os melhores baús. Os outros baús são simples.
- **Templos menores** espalhados pelas terras, com um guardião da terra e baús simples.
- **Senhores mais fortes**: cada senhor deixa o **Selo** dele ao cair; quebre no chão e ele volta um nível mais forte (bate 30% mais forte e aguenta 60% mais por nível), deixando mais Núcleos Lendários e Hihiirokane.

## Novidades da 2.0.0
- **Seis biomas novos**, cada um com seu templo, sua música e seu senhor, sem repetir:

| Bioma | Senhor (deixa a espada dele) | Guardião |
|---|---|---|
| Planície das Cerejeiras | Kagemaru → Akatsuki ★★★ | Akaoni |
| Vale da Neve Eterna | Yukihime → Yukikaze ★★★ | Aooni |
| Bambuzal das Sombras | Hanzo, o Mestre do Vazio → Katana do Vazio ★★★ | Kuzunoha |
| Floresta do Dragão | Ryuo, o Rei Dragão → Katana do Dragão ★★★ | Karasu |
| Terras Vulcânicas | Suzaku, a Fênix Imortal → Katana da Fênix ★★★ | Kasha |
| **Terra do Rei Demônio** | **Shuten, o Rei Demônio** → **Tenma ★★★★** | os cinco guardiões |

- **Templos enormes** (61 x 93 blocos): muralha com torii gigante, pátio com torres de vigia e gaiolas de servos, segunda muralha com portão, pátio do meio com lagos e salões de dois andares, e um **pagode de três andares** (servos no primeiro, guardião e mais servos no segundo, o senhor no terceiro). Use `/locate structure katanaslendarias:sakura_temple` (ou snow, bamboo, dragon, volcano, demon).
- **Shuten só existe um no mundo**. Derrotado, deixa o **Coração do Rei Demônio**, que o traz de volta.
- **Servos**: Ashigaru Amaldiçoado, Shinobi das Sombras e Arqueiro Fantasma. Na Terra do Rei Demônio eles andam soltos.
- **Katana do Andarilho**: fácil de fazer (2 ferros e 1 graveto), começa com 10 de dano e é afiada com Pedras de Amolar até +15 (40 de dano).
- **Técnicas de 1 a 5 estrelas** em pergaminhos (chefes e baús). A Katana do Andarilho aprende uma; só troca por uma de mais estrelas.
- **Níveis** em todas as katanas: a descrição mostra as estrelas, e o menu criativo e o livro estão separados por nível.
- **Músicas**: cada bioma tem a sua, cada senhor tem a sua de batalha, e o Rei Demônio tem uma só dele (veja os créditos abaixo).
- **Botão do meio do mouse** marca o inimigo. O jogo fica sempre em 3ª pessoa, onde as animações aparecem certas.
- Quem é arremessado por um chefe não morre da queda.

## Novidades da 1.8.0
- **Primeiro chefe: Kagemaru, o Shogun Caído.** Um samurai gigante (quase 4 blocos) com 900 de vida e barra de chefe. A luta tem três fases:
  - **Fase 1:** corte relâmpago (iai) que atravessa você, ondas de corte carmesim pelo chão e um salto que cai como meteoro.
  - **Fase 2, Despertar das Lâminas:** as espadas dele chovem do céu em cima de cada inimigo, e um espectro gigante corta o campo inteiro à frente.
  - **Fase 3, Lua de Sangue:** o céu escurece, uma lua vermelha nasce atrás dele e ondas de corte saem em todas as direções.
- **Selo do Shogun Caído:** use no chão para o ritual (três badaladas, pilares de luz, raios) e ele se ergue. Receita: fragmentos de netherite nos cantos, crânios de esqueleto wither em cima e embaixo, blocos de ouro nos lados e um olho do fim no centro.
- **Santuário Selado:** um templo raro com torii, lanternas e um altar. Aparece sozinho em florestas, planícies, cerejeiras e taigas, e o baú do altar guarda um selo e tesouros.
- **Recompensa:** 2 Núcleos Lendários, o selo de volta (para lutar de novo) e muita experiência.
- Nenhum golpe tira mais que 6% da vida dele, então nenhum truque sozinho acaba com a luta.

## Novidades da 1.7.0
- **Três armaduras novas**, uma por estrela, com modelo, animações e sons próprios:

| Armadura | Poderes (Z, H, J, I) e recarga | Passivo |
|---|---|---|
| ★ do Lobo | Bote do Lobo (2,5 s), Alcateia (30 s) | Velocidade, visão noturna |
| ★★ de Raijin | Passo do Trovão (3 s), Tambores de Raijin (13 s), Corpo Elétrico (21 s) | Velocidade II, Pressa, imune a raios |
| ★★★ de Amaterasu | Ascensão Solar (20 s), Espelho de Yata (16 s), Chamas Negras (13 s), Amanhecer (26 s) | Imune a fogo, sem dano de queda; de dia, Força II e Regeneração |

- **Três katanas novas**:

| Katana | B | N | Habilidade inata | Ultimate | Efeito próprio |
|---|---|---|---|---|---|
| ★ Tinta | Uma pincelada que corta e cega | Mancha de tinta: cega todos e te esconde | Círculo de Um Só Fôlego | Poema da Morte | O 3º golpe no mesmo alvo estoura em tinta |
| ★★ Fio do Destino | Laça os inimigos e puxa até você | Teia que prende e depois corta | Fio Vermelho | Teia do Destino | O dano passa para o inimigo mais próximo |
| ★★★ Constelação | Nove cometas | Teleporte de até 26 blocos | Corte Estelar | A Última Constelação | Chance de uma estrela cair no alvo, maior à noite |

- **Receitas das armaduras**: Lobo na bancada (peça de diamante, 4 blocos de osso e 4 couros); Raijin ← Lobo + para-raios; Amaterasu ← Raijin + Totem da Imortalidade e Núcleo Lendário.
- **Receitas das katanas**: Tinta na bancada (bolsa de tinta brilhante, bloco de diamante, bolsas de tinta e vara de breeze); Fio do Destino ← Tinta + teia de aranha; Constelação ← Fio do Destino + luneta e Núcleo Lendário.

## Créditos das músicas
As músicas são de **[alkakrab](https://alkakrab.itch.io)**: [Free 20 Asian Fantasy Tracks Music Pack](https://alkakrab.itch.io/free-20-asian-fantasy-tracks-music-pack-no-ai) e [Fantasy Boss Battle Music Pack Vol. 2](https://alkakrab.itch.io/fantasy-boss-battle-music-pack-vol-2), usadas no mod com a permissão do autor.

- As faixas foram só cortadas, repetidas em loop, com fade e ajuste de volume.
- As músicas não são oferecidas para baixar separadas. Não extraia do mod nem redistribua; pegue na página do autor.
- As músicas não fazem parte da licença do código do mod e não estão neste repositório (só no arquivo do mod publicado).
