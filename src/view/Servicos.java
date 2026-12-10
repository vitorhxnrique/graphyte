package view;

import bo.Coordenador;
import bo.ModeloBO;
import bo.PedidoBO;
import bo.UsuarioBO;
import bo.WorkerBO;
import vo.Usuario;

public record Servicos(
        Usuario administrador,
        UsuarioBO usuarios,
        WorkerBO computadores,
        PedidoBO pedidos,
        ModeloBO modelos,
        Coordenador coordenador,
        RegistroDeEventos eventos) {
}
