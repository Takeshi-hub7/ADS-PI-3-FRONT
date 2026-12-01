package com.lojaroupas.service.mock;

import com.lojaroupas.model.Locacao;
import com.lojaroupas.service.LocacaoService;
import com.lojaroupas.service.ServiceException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Locações falsas em memória, para o modo de teste. Aplica a mesma
 * regra de bloqueio da API: a peça fica ocupada do dia do evento até o
 * dia da devolução, inclusive.
 */
public class LocacaoServiceMock implements LocacaoService {

    /** Locações registradas nesta execução. */
    private final List<Locacao> base = new ArrayList<>();

        /** Usuário que consta como autor das locações de exemplo. */
    private static final int ID_USUARIO_DEMONSTRACAO = 1;

    /** Próximo identificador a usar. */
    private int proximoId = 1;


    /**
     * Cria o serviço já com locações de exemplo para a demonstração.
     * As datas são relativas a hoje, então o Início, as Locações e o
     * Financeiro sempre aparecem preenchidos no modo de teste.
     */
    public LocacaoServiceMock() {
        LocalDate hoje = LocalDate.now();
        semear(1, 1, hoje.plusDays(3), hoje.plusDays(5), List.of(1, 2));
        semear(2, 2, hoje.plusDays(10), hoje.plusDays(12), List.of(3));
        semear(3, 1, hoje.minusDays(12), hoje.minusDays(10), List.of(1));
        semear(1, 2, hoje.minusDays(40), hoje.minusDays(38), List.of(2));
        semear(2, 1, hoje.minusDays(70), hoje.minusDays(68), List.of(1, 3));
        semear(3, 2, hoje.minusDays(100), hoje.minusDays(98), List.of(2));
    }

    /**
     * Adiciona uma locação de exemplo à base, sem validações.
     *
     * @param idCliente cliente da locação
     * @param idFuncionario funcionário responsável
     * @param evento data do evento
     * @param devolucao data de devolução
     * @param idsPecas peças da locação
     */
    private void semear(int idCliente, int idFuncionario, LocalDate evento,
            LocalDate devolucao, List<Integer> idsPecas) {
        base.add(new Locacao(proximoId++, idCliente,
                ID_USUARIO_DEMONSTRACAO, idFuncionario, evento, devolucao,
                List.copyOf(idsPecas)));
    }

    @Override
    public synchronized List<Locacao> listar() {
        SimuladorRede.aguardar();
        return List.copyOf(base);
    }

    @Override
    public synchronized Locacao criar(Locacao locacao) {
        SimuladorRede.aguardar();
        LocalDate inicio = locacao.dataEvento();
        LocalDate fim = locacao.dataDevolucao() != null
                ? locacao.dataDevolucao() : inicio;
        for (Integer idPeca : locacao.idsPecas()) {
            for (Locacao existente : base) {
                LocalDate fimExistente = existente.dataDevolucao() != null
                        ? existente.dataDevolucao()
                        : existente.dataEvento();
                boolean sobrepoe = !existente.dataEvento().isAfter(fim)
                        && !fimExistente.isBefore(inicio);
                if (sobrepoe && existente.idsPecas().contains(idPeca)) {
                    throw new ServiceException("A peça " + idPeca
                            + " já está locada no período informado");
                }
            }
        }
        Locacao nova = new Locacao(proximoId++, locacao.idCliente(),
                locacao.idUsuario(), locacao.idFuncionario(), inicio,
                locacao.dataDevolucao(), List.copyOf(locacao.idsPecas()));
        base.add(nova);
        return nova;
    }

    @Override
    public synchronized void excluir(Integer idLocacao) {
        SimuladorRede.aguardar();
        base.removeIf(l -> l.idLocacao().equals(idLocacao));
    }
}
