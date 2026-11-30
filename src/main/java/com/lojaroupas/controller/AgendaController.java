package com.lojaroupas.controller;

import com.lojaroupas.model.Cliente;
import com.lojaroupas.model.Funcionario;
import com.lojaroupas.model.Locacao;
import com.lojaroupas.model.Peca;
import com.lojaroupas.service.FabricaServicos;
import com.lojaroupas.util.Alertas;
import com.lojaroupas.util.ExecutorAssincrono;
import com.lojaroupas.util.Formatador;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

/**
 * Controller da tela de agenda: mostra, mês a mês, os dias com evento e
 * com devolução das locações e, ao clicar em um dia, a lista do dia.
 * Usa só os dados das locações; datas de prova e retirada ainda não
 * existem no sistema.
 */
public class AgendaController {

    /** Idioma das datas. */
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    /** Formato do mês no cabeçalho do calendário. */
    private static final DateTimeFormatter MES_ANO =
            DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR);

    /** Formato do dia selecionado. */
    private static final DateTimeFormatter DIA_EXTENSO =
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PT_BR);

    /** Semanas exibidas no calendário (cobre qualquer mês). */
    private static final int SEMANAS = 6;

    /** Dias da semana, começando no domingo. */
    private static final int DIAS_SEMANA = 7;

    /** Tipo do compromisso: evento do cliente. */
    private static final String TIPO_EVENTO = "Evento";

    /** Tipo do compromisso: devolução das peças. */
    private static final String TIPO_DEVOLUCAO = "Devolução";

    /**
     * Dados carregados de uma vez na API.
     *
     * @param clientes clientes cadastrados
     * @param pecas peças do acervo
     * @param funcionarios funcionários (atendentes)
     * @param locacoes locações registradas
     */
    private record Dados(List<Cliente> clientes, List<Peca> pecas,
            List<Funcionario> funcionarios, List<Locacao> locacoes) {
    }

    /**
     * Linha da lista do dia, já com os nomes resolvidos.
     *
     * @param tipo "Evento" ou "Devolução"
     * @param locacao locação de origem
     * @param cliente nome do cliente
     * @param telefone telefone do cliente
     * @param pecas códigos das peças
     * @param pecasDetalhe códigos e descrições das peças
     * @param atendente nome do atendente
     */
    private record Compromisso(String tipo, Locacao locacao, String cliente,
            String telefone, String pecas, String pecasDetalhe,
            String atendente) {
    }

    /** Mês e ano exibidos. */
    @FXML
    private Label rotuloMes;

    /** Quantidade de eventos e devoluções no mês. */
    @FXML
    private Label rotuloResumoMes;

    /** Grade do calendário. */
    @FXML
    private GridPane gradeCalendario;

    /** Dia selecionado por extenso. */
    @FXML
    private Label rotuloDia;

    /** Quantidade de compromissos do dia. */
    @FXML
    private Label rotuloResumoDia;

    /** Lista do dia selecionado. */
    @FXML
    private TableView<Compromisso> tabelaDia;

    /** Coluna do tipo. */
    @FXML
    private TableColumn<Compromisso, String> colunaTipo;

    /** Coluna do cliente. */
    @FXML
    private TableColumn<Compromisso, String> colunaCliente;

    /** Coluna das peças. */
    @FXML
    private TableColumn<Compromisso, String> colunaPecas;

    /** Detalhes da linha selecionada. */
    @FXML
    private Label rotuloDetalhe;

    /** Mês exibido no calendário. */
    private YearMonth mesAtual = YearMonth.now();

    /** Dia selecionado. */
    private LocalDate diaSelecionado = LocalDate.now();

    /** Compromissos de todas as locações, por data. */
    private Map<LocalDate, List<Compromisso>> agenda = Map.of();

    /** Configura a grade e a tabela e carrega os dados. */
    @FXML
    private void initialize() {
        for (int i = 0; i < DIAS_SEMANA; i++) {
            ColumnConstraints coluna = new ColumnConstraints();
            coluna.setPercentWidth(100.0 / DIAS_SEMANA);
            coluna.setHgrow(Priority.ALWAYS);
            gradeCalendario.getColumnConstraints().add(coluna);
        }
        gradeCalendario.getRowConstraints().add(new RowConstraints());
        for (int i = 0; i < SEMANAS; i++) {
            RowConstraints linha = new RowConstraints();
            linha.setVgrow(Priority.ALWAYS);
            linha.setMinHeight(58);
            gradeCalendario.getRowConstraints().add(linha);
        }

        colunaTipo.setCellValueFactory(d ->
                new ReadOnlyStringWrapper(d.getValue().tipo()));
        colunaCliente.setCellValueFactory(d ->
                new ReadOnlyStringWrapper(d.getValue().cliente()));
        colunaPecas.setCellValueFactory(d ->
                new ReadOnlyStringWrapper(d.getValue().pecas()));
        tabelaDia.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabelaDia.setPlaceholder(new Label("Nada marcado para este dia."));
        tabelaDia.getSelectionModel().selectedItemProperty().addListener(
                (obs, antigo, novo) -> exibirDetalhe(novo));

        desenharCalendario();
        exibirDia();
        carregar();
    }

    /** Busca clientes, peças, funcionários e locações. */
    @FXML
    private void carregar() {
        ExecutorAssincrono.executar(
                () -> new Dados(
                        FabricaServicos.obterClienteService().listar(),
                        FabricaServicos.obterPecaService().listar(),
                        FabricaServicos.obterFuncionarioService().listarTodos(),
                        FabricaServicos.obterLocacaoService().listar()),
                this::montarAgenda,
                erro -> Alertas.exibirErro(
                        "Não foi possível carregar a agenda",
                        ExecutorAssincrono.obterMensagem(erro)));
    }

    /** Volta um mês. */
    @FXML
    private void mesAnterior() {
        mesAtual = mesAtual.minusMonths(1);
        desenharCalendario();
    }

    /** Avança um mês. */
    @FXML
    private void proximoMes() {
        mesAtual = mesAtual.plusMonths(1);
        desenharCalendario();
    }

    /** Volta para o mês atual e seleciona o dia de hoje. */
    @FXML
    private void irParaHoje() {
        selecionar(LocalDate.now());
    }

    /**
     * Transforma as locações em compromissos (evento e devolução),
     * agrupados por data, e redesenha a tela.
     *
     * @param dados clientes, peças, funcionários e locações
     */
    private void montarAgenda(Dados dados) {
        Map<Integer, Cliente> clientes = dados.clientes().stream().collect(
                Collectors.toMap(Cliente::getIdCliente, Function.identity(),
                        (a, b) -> a));
        Map<Integer, Peca> pecas = dados.pecas().stream().collect(
                Collectors.toMap(Peca::idPeca, Function.identity(),
                        (a, b) -> a));
        Map<Integer, String> atendentes = dados.funcionarios().stream()
                .collect(Collectors.toMap(Funcionario::idFuncionario,
                        Funcionario::nome, (a, b) -> a));

        List<Compromisso> todos = new ArrayList<>();
        for (Locacao l : dados.locacoes()) {
            Cliente cliente = clientes.get(l.idCliente());
            List<Peca> itens = l.idsPecas() == null ? List.of()
                    : l.idsPecas().stream().map(pecas::get)
                            .filter(Objects::nonNull).toList();
            String codigos = itens.stream().map(Peca::codigoUnico)
                    .collect(Collectors.joining(", "));
            String detalhe = itens.stream()
                    .map(p -> p.codigoUnico() + " " + p.descricao())
                    .collect(Collectors.joining(", "));
            String nome = cliente == null ? "–" : cliente.getNome();
            String telefone = cliente == null ? "" : cliente.getTelefone();
            String atendente = atendentes.getOrDefault(l.idFuncionario(), "–");
            if (l.dataEvento() != null) {
                todos.add(new Compromisso(TIPO_EVENTO, l, nome, telefone,
                        codigos, detalhe, atendente));
            }
            if (l.dataDevolucao() != null) {
                todos.add(new Compromisso(TIPO_DEVOLUCAO, l, nome, telefone,
                        codigos, detalhe, atendente));
            }
        }
        agenda = todos.stream().collect(Collectors.groupingBy(
                c -> data(c), Collectors.collectingAndThen(Collectors.toList(),
                        lista -> lista.stream().sorted(Comparator
                                .comparing(Compromisso::tipo).reversed()
                                .thenComparing(Compromisso::cliente))
                                .toList())));
        desenharCalendario();
        exibirDia();
    }

    /**
     * Data em que o compromisso acontece.
     *
     * @param c compromisso
     * @return data do evento ou da devolução
     */
    private static LocalDate data(Compromisso c) {
        return TIPO_EVENTO.equals(c.tipo()) ? c.locacao().dataEvento()
                : c.locacao().dataDevolucao();
    }

    /** Redesenha a grade do mês exibido. */
    private void desenharCalendario() {
        String mes = mesAtual.format(MES_ANO);
        rotuloMes.setText(mes.substring(0, 1).toUpperCase() + mes.substring(1));
        gradeCalendario.getChildren().clear();

        for (int i = 0; i < DIAS_SEMANA; i++) {
            DayOfWeek dia = DayOfWeek.SUNDAY.plus(i);
            Label nome = new Label(dia.getDisplayName(TextStyle.SHORT, PT_BR)
                    .replace(".", ""));
            nome.getStyleClass().add("dia-semana");
            nome.setMaxWidth(Double.MAX_VALUE);
            nome.setAlignment(Pos.CENTER);
            gradeCalendario.add(nome, i, 0);
        }

        LocalDate primeiro = mesAtual.atDay(1);
        int recuo = primeiro.getDayOfWeek().getValue() % DIAS_SEMANA;
        LocalDate inicio = primeiro.minusDays(recuo);
        LocalDate hoje = LocalDate.now();
        for (int i = 0; i < SEMANAS * DIAS_SEMANA; i++) {
            LocalDate data = inicio.plusDays(i);
            gradeCalendario.add(criarCelula(data, hoje),
                    i % DIAS_SEMANA, 1 + i / DIAS_SEMANA);
        }

        long eventos = contar(TIPO_EVENTO);
        long devolucoes = contar(TIPO_DEVOLUCAO);
        rotuloResumoMes.setText("No mês: " + plural(eventos, "evento", "eventos")
                + " · " + plural(devolucoes, "devolução", "devoluções"));
    }

    /**
     * Cria a célula de um dia, com o número e as marcações.
     *
     * @param data dia da célula
     * @param hoje data de hoje
     * @return célula pronta para a grade
     */
    private VBox criarCelula(LocalDate data, LocalDate hoje) {
        VBox celula = new VBox(2);
        celula.getStyleClass().add("dia-calendario");
        celula.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        if (!YearMonth.from(data).equals(mesAtual)) {
            celula.getStyleClass().add("fora-do-mes");
        }
        if (data.equals(hoje)) {
            celula.getStyleClass().add("hoje");
        }
        if (data.equals(diaSelecionado)) {
            celula.getStyleClass().add("selecionado");
        }

        Label numero = new Label(String.valueOf(data.getDayOfMonth()));
        numero.getStyleClass().add("dia-numero");
        celula.getChildren().add(numero);

        List<Compromisso> doDia = agenda.getOrDefault(data, List.of());
        long eventos = doDia.stream()
                .filter(c -> TIPO_EVENTO.equals(c.tipo())).count();
        long devolucoes = doDia.size() - eventos;
        HBox marcas = new HBox(8);
        if (eventos > 0) {
            Label marca = new Label("● " + eventos);
            marca.getStyleClass().add("marca-evento");
            marcas.getChildren().add(marca);
        }
        if (devolucoes > 0) {
            Label marca = new Label("● " + devolucoes);
            marca.getStyleClass().add("marca-devolucao");
            marcas.getChildren().add(marca);
        }
        celula.getChildren().add(marcas);
        if (!doDia.isEmpty()) {
            Tooltip.install(celula, new Tooltip(
                    plural(eventos, "evento", "eventos") + " · "
                    + plural(devolucoes, "devolução", "devoluções")));
        }
        celula.setOnMouseClicked(e -> selecionar(data));
        return celula;
    }

    /**
     * Seleciona um dia, mudando de mês se for preciso.
     *
     * @param data dia escolhido
     */
    private void selecionar(LocalDate data) {
        diaSelecionado = data;
        mesAtual = YearMonth.from(data);
        desenharCalendario();
        exibirDia();
    }

    /** Preenche o painel do dia selecionado. */
    private void exibirDia() {
        String dia = diaSelecionado.format(DIA_EXTENSO);
        rotuloDia.setText(dia.substring(0, 1).toUpperCase() + dia.substring(1));
        List<Compromisso> doDia = agenda.getOrDefault(diaSelecionado, List.of());
        tabelaDia.getItems().setAll(doDia);
        rotuloResumoDia.setText(doDia.isEmpty() ? "Sem eventos nem devoluções"
                : plural(doDia.size(), "compromisso", "compromissos")
                        + " · clique em uma linha para ver os detalhes");
        exibirDetalhe(null);
    }

    /**
     * Mostra os detalhes do compromisso selecionado na lista do dia.
     *
     * @param c compromisso, ou {@code null} para limpar
     */
    private void exibirDetalhe(Compromisso c) {
        if (c == null) {
            rotuloDetalhe.setText("");
            return;
        }
        Locacao l = c.locacao();
        StringBuilder texto = new StringBuilder()
                .append("Locação nº ").append(l.idLocacao())
                .append("\nCliente: ").append(c.cliente());
        if (c.telefone() != null && !c.telefone().isBlank()) {
            texto.append(" · ").append(c.telefone());
        }
        texto.append("\nPeças: ").append(c.pecasDetalhe().isEmpty()
                ? "–" : c.pecasDetalhe())
                .append("\nEvento: ").append(l.dataEvento() == null ? "–"
                        : Formatador.formatarData(l.dataEvento()))
                .append(" · Devolução: ").append(l.dataDevolucao() == null
                        ? "–" : Formatador.formatarData(l.dataDevolucao()))
                .append("\nAtendente: ").append(c.atendente());
        rotuloDetalhe.setText(texto.toString());
    }

    /**
     * Conta os compromissos de um tipo no mês exibido.
     *
     * @param tipo "Evento" ou "Devolução"
     * @return quantidade no mês
     */
    private long contar(String tipo) {
        return agenda.entrySet().stream()
                .filter(e -> YearMonth.from(e.getKey()).equals(mesAtual))
                .flatMap(e -> e.getValue().stream())
                .filter(c -> tipo.equals(c.tipo())).count();
    }

    /**
     * Escreve a quantidade com a palavra no singular ou no plural.
     *
     * @param n quantidade
     * @param singular palavra no singular
     * @param plural palavra no plural
     * @return texto como "1 evento" ou "3 eventos"
     */
    private static String plural(long n, String singular, String plural) {
        return n + " " + (n == 1 ? singular : plural);
    }
}
