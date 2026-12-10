package bo;

import exception.GraphyteException;
import vo.Administrador;

public class DadosDeDemonstracao {
    public static final String SENHA_PADRAO = "123456";

    private final UsuarioBO usuarioBO;
    private final WorkerBO workerBO;

    public DadosDeDemonstracao(UsuarioBO usuarioBO, WorkerBO workerBO) {
        this.usuarioBO = usuarioBO;
        this.workerBO = workerBO;
    }

    public void criar(Administrador administrador, boolean modoSimulado) throws GraphyteException {
        usuarioBO.cadastrar(administrador, "COMUM", "Ana Souza", "ana", SENHA_PADRAO);
        usuarioBO.cadastrar(administrador, "COMUM", "Caio Melo", "caio", SENHA_PADRAO);
        usuarioBO.cadastrar(administrador, "AVANCADO", "Bruno Lima", "bruno", SENHA_PADRAO);
        if (modoSimulado) {
            workerBO.cadastrar(administrador, "PC 01", "lab-pc01", null, null);
            workerBO.cadastrar(administrador, "PC 02", "lab-pc02", null, null);
            workerBO.cadastrar(administrador, "PC 03", "lab-pc03", null, null);
        } else {
            workerBO.cadastrar(administrador, "Este PC", "127.0.0.1", null, null);
        }
    }
}
