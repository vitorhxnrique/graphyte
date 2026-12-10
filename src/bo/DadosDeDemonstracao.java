package bo;

import exception.GraphyteException;
import vo.Administrador;

public class DadosDeDemonstracao {
    private final UsuarioBO usuarioBO;
    private final WorkerBO workerBO;

    public DadosDeDemonstracao(UsuarioBO usuarioBO, WorkerBO workerBO) {
        this.usuarioBO = usuarioBO;
        this.workerBO = workerBO;
    }

    public void criar(Administrador administrador, boolean modoSimulado) throws GraphyteException {
        usuarioBO.cadastrar(administrador, "COMUM", "user1", "user1", "user1");
        usuarioBO.cadastrar(administrador, "COMUM", "user2", "user2", "user2");
        usuarioBO.cadastrar(administrador, "AVANCADO", "user3", "user3", "user3");
        if (modoSimulado) {
            workerBO.cadastrar(administrador, "PC 01", "lab-pc01", null, null);
            workerBO.cadastrar(administrador, "PC 02", "lab-pc02", null, null);
            workerBO.cadastrar(administrador, "PC 03", "lab-pc03", null, null);
        } else {
            workerBO.cadastrar(administrador, "Este PC", "127.0.0.1", null, null);
        }
    }
}
