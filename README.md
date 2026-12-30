<p align="center"><img src="icone.png" width="96" alt="Ícone do Serpdroid OS"></p>

# Serpdroid OS

**Serpdroid OS** é um launcher (tela inicial alternativa) para Android, feito por Antônio Ângelo. Organiza aplicativos em páginas; o Plus também inclui gaveta de apps, widgets e personalização. O Serpdroid não substitui o Android. Instale o APK e escolha o Serpdroid como tela inicial nas configurações do aparelho.

Acesse o [site oficial do Serpdroid OS](https://antnewscript.github.io/Serpdroid-v1git/) para conhecer as edições e baixar os APKs.

A história do projeto está no **[Devlog](DEVLOG.md)**.

São duas edições:

| Edição | Para quais celulares | Baixar |
|---|---|---|
| **Serpdroid Plus 2.13** | Android 10 ou mais novo | [SerpdroidPlus_v2.13.apk](SerpdroidPlus_v2.13.apk) |
| **Serpdroid Clássico (v25)** | Android 5.1, feito para o Galaxy J1 Mini | [SerpdroidOS_v25.apk](SerpdroidOS_v25.apk) |

## Serpdroid Assistente (app separado, em teste)

O assistente-gato é um app separado do launcher Serpdroid OS. Ele pode ser instalado ao lado do Serpdroid em Android 5.1 ou mais recente e conversa com um modelo Ollama que roda em um PC na mesma rede Wi-Fi. O celular não executa o modelo localmente; o PC precisa ficar ligado.

1. No PC, instale Python 3 e [Ollama](https://ollama.com/), baixe um modelo (`ollama pull qwen2.5:3b`) e baixe o [SerpDesk.html](https://raw.githubusercontent.com/antnewscript/SerpDesk/main/SerpDesk.html) e o [serpdesk_local.py](https://raw.githubusercontent.com/antnewscript/SerpDesk/main/serpdesk_local.py) para a mesma pasta.
2. Na pasta onde está `serpdesk_local.py`, execute `python serpdesk_local.py --lan` (no Windows, pode usar `py -3 serpdesk_local.py --lan`). Anote o endereço e o código temporário que aparecem no terminal.
3. Baixe o [APK de teste do Serpdroid Assistente](https://github.com/antnewscript/Serpdroid-v1git/releases/download/serpdroid-assistente-v1.0.0-alpha.1/SerpdroidAssistente.apk), instale-o no celular, e informe o endereço e o código do PC.

Use apenas em uma rede Wi-Fi confiável. A conexão entre celular e PC é local e não criptografada. O modo tarefas ajuda a planejar, mas não controla o aparelho nem acessa arquivos ou calendário. Esta é uma versão inicial de teste, assinada com uma chave de depuração e distribuída como pré-lançamento; não atualiza nem substitui o launcher Serpdroid. O Android pode pedir permissão para instalar apps baixados fora da loja.

## Serpdroid Plus

> As versões 2.13 e v25 existem neste repositório, mas **ainda não foram testadas em um celular**. Se algo falhar, anote o que você fez e o modelo do aparelho.

### Recursos

- **Tela inicial de verdade:** páginas para os lados, ícones que você arrasta para onde quiser e pastas
- **Gaveta de apps:** deslize para cima para ver todos, com pesquisa
- **Widgets:** deslize para a página da esquerda para ver relógio, clima, bateria e sua nota
- **Painel:** deslize para baixo para ver atalhos e notificações, com foto quando o app envia
- **Personalizar:** foto sua de fundo, cores que acompanham a foto, formato e tamanho dos ícones
- Bloqueio por PIN, bloco de notas, SerpDrive com HTTPS e SerpStore
- NFC, lanterna e outros recursos aparecem conforme o que o aparelho tem
- Pagamento por aproximação feito pela Carteira do Google

### Como usar

| Para | Faça |
|---|---|
| Ver todos os apps | Deslize para cima |
| Colocar um app na tela | Na gaveta, segure o app |
| Mover um ícone | Segure e arraste. Para outra página, passe sobre "‹ Página" ou "Página ›" e solte no lugar |
| Criar pasta | Arraste um app para cima de outro |
| Tirar da pasta | Abra a pasta e segure o app |
| Remover da tela | Arraste até "Remover" |

### Instalar

1. Baixe o APK no celular e abra o arquivo.
2. Se o Android pedir, permita instalar apps dessa fonte.
3. Para usar como tela inicial: **Central > Personalizar > Usar como tela inicial do celular**.

### Liberar notificações

No painel, toque em **Liberar notificações**. No Android 13 ou mais novo, o sistema pode dizer que a configuração é restrita. Nesse caso, abra as informações do app, toque nos três pontinhos, permita as configurações restritas e tente de novo.

### SerpDrive no computador

O celular e o computador precisam estar na mesma rede Wi-Fi. O navegador avisa sobre o certificado porque ele é criado pelo próprio celular: confira se a impressão digital SHA-256 é a mesma que aparece no app antes de continuar.

### O celular não deixa instalar?

Baixe a [versão direta](SerpdroidPlus_v2.13_direto.apk). Ela é igual, mas **sem o painel de notificações**, que pede um acesso que o Play Protect costuma bloquear em APK instalado por fora.

## Serpdroid Clássico

| Arquivo | Para que serve |
|---|---|
| [SerpdroidOS_v25.apk](SerpdroidOS_v25.apk) | Versão atual, instalação normal |
| [Serpdroid_v20_TWRP.zip](Serpdroid_v20_TWRP.zip) | Versão pelo TWRP (necessária para as miniaturas dos apps recentes, para atualizar sozinho e para reiniciar o celular) |
| [Serpdroid_TWRP_remover.zip](Serpdroid_TWRP_remover.zip) | Remove o que o TWRP instalou |
| [SerpdroidOS_v7.apk](SerpdroidOS_v7.apk) | Versão anterior |

Recursos: SerpID com PIN, apps em páginas, categorias e pastas, câmera, Wi-Fi com QR Code, SerpDrive, SerpServer (hospeda um site na rede Wi-Fi, com estatísticas, alertas e bloqueio), SerpStore, calculadora, notas, painel de atalhos, notificações, apps recentes e modo desenvolvedor.

Instalar pelo computador, com a Depuração USB ligada:

```
adb install -r SerpdroidOS_v25.apk
```

## Primeira abertura, atualização e reset

> A versão 25 (Clássico) e a 2.13 (Plus) **ainda não foram testadas em um celular**.

- **Tela de "Olá":** arraste para o lado para aceitar os termos, criar seu perfil (nome, PIN e foto) e, se quiser, instalar alguns apps.
- **Atualização automática:** as duas edições consultam o `update.json` deste repositório. Com a tela inicial parada, abre a tela de atualização com 20 segundos de contagem; dá para escolher **Depois** ou **Pular essa versão**. O Android pede um toque em **Instalar**, menos no Clássico instalado pelo TWRP, que instala sozinho e reinicia o celular.
- **Resetar o Serpdroid** (Clássico em **Mais**, Plus na **Central**): pede o PIN, volta os ajustes ao padrão e mostra o "Olá" de novo. Fotos, arquivos, notas, amigos e outros apps ficam.
- **Teclado novo:** mais símbolos, emojis, acentos ao segurar a letra e dois toques em ⇧ para travar maiúsculas.

O Plus só passa a atualizar sozinho a partir da 2.6, que precisa ser instalada à mão.

## Versão 20 e Plus 2.8

- Papéis de parede com fotos e app de **Configurações**.
- Ajuda contra o aviso "DiagMonAgent parou", um app da Samsung.
- **Falar com o criador:** erros, ideias e elogios. O envio direto ainda será ligado; por enquanto dá para copiar ou mandar por outro app. Nada é enviado sem você tocar.

## Novidades nas duas edições

| Recurso | O que faz | Onde abrir no Clássico | Onde abrir no Plus |
|---|---|---|---|
| Amizade Amigável | Bata um celular no outro, confira o código e os dois dizem "Sim". Com o primeiro amigo, o ícone vira **SerpFriends**, com os contatos, chat e ligação de voz (sem vídeo), com fotos, barrinhas de quem está falando, botão de mudo e figurinhas com som | Amizade | Ícone Amizade |
| Telefone | Ligação pelo chip. Sem chip mostra "Sem rede" | Ligar | Ícone Ligar |
| Toques | 7 toques de ligação e 2 sons de abertura | Toques | Ícone Toques |
| Teclado Serpdroid | 3 temas ou sua foto, som de clique, voz, colar e tradução PT/EN | Teclado | Ícone Teclado |
| Termômetro | Temperatura e previsão da cidade escolhida | Termômetro | Ícone Termômetro |
| Termux | Terminal Linux, instalado pela SerpStore | SerpStore | SerpStore |

Amizade, mensagens e voz funcionam com os dois aparelhos **no mesmo Wi-Fi**. Não há servidor: mensagem enviada com o amigo fora da rede fica marcada como não entregue.

## Privacidade

Mensagens e voz entre amigos são cifradas e vão direto de um aparelho ao outro. No teclado, a tradução envia o trecho ao [MyMemory](https://mymemory.translated.net) só quando você toca no botão, e a voz usa o serviço de voz do aparelho (em geral o do Google).

PIN, notas e arquivos ficam no aparelho. No SerpFriends, as mensagens entre redes diferentes (texto, áudio e foto) passam cifradas por um servidor do projeto no Supabase, que guarda o código de cada aparelho cadastrado e as mensagens ainda não entregues, por até 7 dias. No Plus, o nome da cidade que você escolher para o clima é enviado ao [Open-Meteo](https://open-meteo.com). A SerpStore baixa os apps direto dos sites deles.

## Avisos

Projeto pessoal, sem garantia. A SerpStore instala apps de terceiros; no Android 5.1 o download pode falhar por causa de certificados antigos.
