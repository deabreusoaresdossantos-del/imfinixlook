package com.imfinix.look

/**
 * Mapa das 100 ideias de personalização (PDF "Top 100 Ideias").
 * tag: SR = sem root, SH = precisa do Shizuku, RT = precisa de root (como o PDF classificou).
 * status: o que existe de verdade no app hoje.
 */
object IdeasCatalog {

    const val READY = 0    // já existia
    const val NEW = 1      // novo na versão 3.0
    const val PARTIAL = 2  // existe uma parte
    const val NEXT = 3     // dá para fazer sem root: próximos lotes
    const val ROOT = 4     // exige root/LSPosed: não cabe num APK comum

    data class Idea(val n: Int, val title: String, val tag: String, val status: Int, val target: String, val note: String)

    val all: List<Idea> = listOf(
        Idea(1, "Pacote de ícones global", "RT", ROOT, "", ""),
        Idea(2, "Ícones temáticos Material You", "SH", ROOT, "", ""),
        Idea(3, "Formas de ícone alternativas", "RT", ROOT, "", ""),
        Idea(4, "Grade da home configurável", "SR", NEXT, "", "Precisa de um launcher próprio"),
        Idea(5, "Pastas com visual próprio", "SR", NEXT, "", "Precisa de um launcher próprio"),
        Idea(6, "Gaveta com transparência e blur", "SR", NEXT, "", "Precisa de um launcher próprio"),
        Idea(7, "Agrupar apps por cor do ícone", "SR", NEXT, "", "Precisa de um launcher próprio"),
        Idea(8, "Esconder nomes dos apps", "SR", NEXT, "", "Precisa de um launcher próprio"),
        Idea(9, "Velocidade de animação por tipo", "SH", READY, "controle", ""),
        Idea(10, "Backup e restauração", "SR", PARTIAL, "visuais", "Configurações do app; o layout da home depende de um launcher próprio"),
        Idea(11, "Editor visual da lock screen", "RT", ROOT, "", ""),
        Idea(12, "Relógios de bloqueio estilosos", "RT", ROOT, "", ""),
        Idea(13, "Efeito de profundidade", "RT", READY, "depth", ""),
        Idea(14, "Vídeo com profundidade na lock", "RT", ROOT, "", ""),
        Idea(15, "Word art na lock", "SR", NEXT, "", ""),
        Idea(16, "Widgets na tela de bloqueio", "SH", ROOT, "", ""),
        Idea(17, "Clima na tela de bloqueio", "RT", ROOT, "", ""),
        Idea(18, "Now Bar", "RT", ROOT, "", ""),
        Idea(19, "Peek notifications", "RT", ROOT, "", ""),
        Idea(20, "Conjuntos salvos de visual", "SR", NEW, "visuais", ""),
        Idea(21, "AOD tela cheia contínuo", "RT", ROOT, "", ""),
        Idea(22, "Relógios de AOD customizáveis", "RT", ROOT, "", ""),
        Idea(23, "AOD com clima e bateria", "RT", ROOT, "", ""),
        Idea(24, "Edge light nas notificações", "RT", ROOT, "", ""),
        Idea(25, "Letra de música no AOD e na lock", "RT", ROOT, "", ""),
        Idea(26, "AOD por agenda", "RT", ROOT, "", ""),
        Idea(27, "Brilho do AOD separado", "SH", NEXT, "", "Precisa confirmar a chave no XOS"),
        Idea(28, "Imagem ou GIF próprio no AOD", "RT", ROOT, "", ""),
        Idea(29, "Estilos de Wi-Fi e sinal", "RT", ROOT, "", ""),
        Idea(30, "Estilos de bateria", "RT", ROOT, "", ""),
        Idea(31, "Esconder ícones da barra de status", "SR", READY, "controle", ""),
        Idea(32, "Relógio da barra do seu jeito", "RT", ROOT, "", ""),
        Idea(33, "Logo na barra de status", "RT", ROOT, "", ""),
        Idea(34, "Nome da operadora personalizado", "SH", NEXT, "", ""),
        Idea(35, "Letra da música na barra", "SH", ROOT, "", ""),
        Idea(36, "Barra estilo iOS", "RT", ROOT, "", ""),
        Idea(37, "QS separado das notificações", "RT", ROOT, "", ""),
        Idea(38, "Formato das tiles do QS", "RT", ROOT, "", ""),
        Idea(39, "Imagem no cabeçalho do QS", "RT", ROOT, "", ""),
        Idea(40, "Relógio custom no cabeçalho do QS", "RT", ROOT, "", ""),
        Idea(41, "Blur e transparência do painel", "RT", ROOT, "", ""),
        Idea(42, "Widgets dentro do QS", "RT", ROOT, "", ""),
        Idea(43, "Abrir o QS direto", "RT", NEW, "gestos", "Pela ação Ajustes rápidos da Alça de Borda"),
        Idea(44, "Painel mais silencioso", "RT", ROOT, "", ""),
        Idea(45, "Motor Material You turbinado", "SH", NEXT, "", "Precisa testar no XOS"),
        Idea(46, "Cor de destaque no sistema inteiro", "RT", ROOT, "", ""),
        Idea(47, "Criador de tema a partir de foto", "SR", NEW, "temas", "Aplica no app; o tema vai em Meus Visuais"),
        Idea(48, "Escuro AMOLED por app", "SH", ROOT, "", ""),
        Idea(49, "Tema claro/escuro pela luz ambiente", "SH", NEXT, "", ""),
        Idea(50, "Importar e exportar temas", "SR", NEW, "visuais", ""),
        Idea(51, "Monet em apps de terceiros", "RT", ROOT, "", ""),
        Idea(52, "Raio de canto da interface", "RT", ROOT, "", ""),
        Idea(53, "Troca de fonte do sistema sem root", "SR", NEXT, "", "Depende do mecanismo de fontes do XOS"),
        Idea(54, "Fontes por área", "RT", ROOT, "", ""),
        Idea(55, "Trocar os emojis do sistema", "RT", ROOT, "", ""),
        Idea(56, "Fonte e DPI por app", "RT", ROOT, "", ""),
        Idea(57, "Fontes temáticas da comunidade", "RT", ROOT, "", ""),
        Idea(58, "Restaurar fonte padrão com 1 toque", "SR", NEXT, "", ""),
        Idea(59, "Wallpaper dinâmico por IA", "SR", NEXT, "", ""),
        Idea(60, "Recorte de sujeito por IA", "SR", READY, "depth", ""),
        Idea(61, "Carrossel de wallpapers", "SR", NEW, "carrossel", ""),
        Idea(62, "Vídeo como wallpaper", "RT", NEXT, "", "Um live wallpaper resolve sem root"),
        Idea(63, "Criador de live wallpaper", "SR", NEXT, "", ""),
        Idea(64, "Super wallpapers 3D", "RT", ROOT, "", ""),
        Idea(65, "Filtros e ajustes no wallpaper", "SR", NEW, "lab", ""),
        Idea(66, "Wallpaper que segue o clima", "SR", NEXT, "", "Precisa de internet e localização"),
        Idea(67, "Gestos laterais configuráveis", "SH", NEW, "gestos", "Via serviço de acessibilidade"),
        Idea(68, "Toque na traseira", "SH", NEXT, "", ""),
        Idea(69, "Gestos de 3 dedos", "RT", ROOT, "", ""),
        Idea(70, "Sensibilidade do gesto de voltar", "RT", ROOT, "", ""),
        Idea(71, "Barra de gestos personalizada", "RT", ROOT, "", ""),
        Idea(72, "Atalhos nos cantos inferiores", "RT", NEXT, "", "Dá para fazer com alças nos cantos"),
        Idea(73, "Painel lateral Smart Edge", "SR", PARTIAL, "gestos", "Versão básica: lista de apps pela alça"),
        Idea(74, "Teclas de volume espertas", "RT", NEXT, "", "Via eventos de tecla da acessibilidade"),
        Idea(75, "Botão lateral remapeado", "RT", ROOT, "", ""),
        Idea(76, "Velocidade fina das animações", "SH", READY, "controle", ""),
        Idea(77, "Animação de carregamento", "RT", ROOT, "", ""),
        Idea(78, "Ícone e animação da digital", "RT", ROOT, "", ""),
        Idea(79, "Transição AOD para lock", "RT", ROOT, "", ""),
        Idea(80, "Blur avançado no sistema", "RT", ROOT, "", ""),
        Idea(81, "Estilo dos recentes", "RT", ROOT, "", ""),
        Idea(82, "Painel de volume estilizado", "RT", ROOT, "", ""),
        Idea(83, "Volume por app", "RT", ROOT, "", ""),
        Idea(84, "Mais níveis de volume", "RT", ROOT, "", ""),
        Idea(85, "Smart Pause", "RT", ROOT, "", ""),
        Idea(86, "Visualizador de áudio (Pulse)", "RT", ROOT, "", ""),
        Idea(87, "Sons e vibração por contexto", "SR", NEXT, "", ""),
        Idea(88, "Widgets de terceiros na lock", "SH", ROOT, "", ""),
        Idea(89, "Pilha de widgets rotativa", "SR", NEXT, "", ""),
        Idea(90, "Galeria de presets KWGT", "SR", NEXT, "", ""),
        Idea(91, "Widgets de monitoramento", "SR", NEW, "widgets", "RAM, armazenamento e bateria (sem CPU: o Android bloqueia)"),
        Idea(92, "Widget de clima animado", "SR", NEXT, "", "Precisa de internet e localização"),
        Idea(93, "Mini-player de música", "SR", NEXT, "", ""),
        Idea(94, "Ilha dinâmica no furo da câmera", "SH", NEXT, "", ""),
        Idea(95, "Anel de progresso no furo", "RT", ROOT, "", ""),
        Idea(96, "Estilos de notificação", "RT", ROOT, "", ""),
        Idea(97, "Histórico e filtros de notificação", "SR", PARTIAL, "notificacoes", "Histórico pronto; faltam filtros por app e palavra"),
        Idea(98, "Log de toasts e sons do sistema", "SR", NEXT, "", ""),
        Idea(99, "Auto-expandir notificações", "RT", ROOT, "", ""),
        Idea(100, "Central de controle do aparelho", "SH", PARTIAL, "controle", "DPI e taxa de atualização globais; regras por app ficam para depois")

    )

    fun count(status: Int): Int = all.count { it.status == status }
}
