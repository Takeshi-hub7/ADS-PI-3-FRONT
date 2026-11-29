
package com.lojaroupas.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.beans.property.ReadOnlyStringWrapper;

/**
 * Controller inicial da tela de trajes.
 *
 * Nesta etapa, a tela possui somente estrutura visual.
 * A integração com a API será implementada após verificarmos
 * o modelo e os serviços disponíveis no Back-End.
 */
public class TrajesController {

    @FXML
    private TextField campoCodigo;

    @FXML
    private TextField campoBusca;

    @FXML
    private ComboBox<String> campoFiltroCategoria;

    @FXML
    private TableView<Object> tabelaTrajes;

    @FXML
    private TableColumn<Object, String> colunaCodigo;

    @FXML
    private TableColumn<Object, String> colunaNome;

    @FXML
    private TableColumn<Object, String> colunaCategoria;

    @FXML
    private TableColumn<Object, String> colunaTamanho;

    @FXML
    private TableColumn<Object, String> colunaPreco;

    @FXML
    private TableColumn<Object, String> colunaStatus;

    @FXML
    private Label rotuloTotal;

    @FXML
    private Label rotuloTituloFormulario;

    @FXML
    private TextField campoCodigoForm;

    @FXML
    private TextField campoNome;

    @FXML
    private ComboBox<String> campoCategoria;

    @FXML
    private ComboBox<String> campoTamanho;

    @FXML
    private TextField campoPreco;

    @FXML
    private ComboBox<String> campoStatus;

    @FXML
    private Label rotuloErro;

    @FXML
    private Button botaoSalvar;

    @FXML
    private Button botaoExcluir;

    /**
     * Inicializa os componentes da tela.
     */
    @FXML
    private void initialize() {
        configurarTabela();

        campoFiltroCategoria.setItems(
                FXCollections.observableArrayList(
                        "Todos", "Social", "Casual",
                        "Festa", "Cerimonial", "Infantil"));

        campoFiltroCategoria.setValue("Todos");

        campoCategoria.setItems(
                FXCollections.observableArrayList(
                        "Social", "Casual", "Festa",
                        "Cerimonial", "Infantil"));

        campoTamanho.setItems(
                FXCollections.observableArrayList(
                        "PP", "P", "M", "G", "GG", "XG"));

        campoStatus.setItems(
                FXCollections.observableArrayList(
                        "Disponível", "Alugado", "Em manutenção"));

        rotuloTotal.setText("0 trajes cadastrados");
        rotuloErro.setText("");

        botaoExcluir.setDisable(true);
    }

    /**
     * Configura as colunas e a apresentação inicial da tabela.
     */
    private void configurarTabela() {
        colunaCodigo.setCellValueFactory(
                d -> new ReadOnlyStringWrapper(""));

        colunaNome.setCellValueFactory(
                d -> new ReadOnlyStringWrapper(""));

        colunaCategoria.setCellValueFactory(
                d -> new ReadOnlyStringWrapper(""));

        colunaTamanho.setCellValueFactory(
                d -> new ReadOnlyStringWrapper(""));

        colunaPreco.setCellValueFactory(
                d -> new ReadOnlyStringWrapper(""));

        colunaStatus.setCellValueFactory(
                d -> new ReadOnlyStringWrapper(""));

        tabelaTrajes.setPlaceholder(
                new Label("Nenhum traje cadastrado."));

        tabelaTrajes.setItems(
                FXCollections.observableArrayList());
    }
}
