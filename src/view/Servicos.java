package view;

import bo.Coordenador;
import bo.PedidoBO;
import bo.UsuarioBO;
import bo.WorkerBO;
import vo.Usuario;

public record Servicos(
        Usuario administrador,
        UsuarioBO usuarios,
        WorkerBO computadores,
        PedidoBO pedidos,
        Coordenador coordenador,
        RegistroDeEventos eventos) {
}
