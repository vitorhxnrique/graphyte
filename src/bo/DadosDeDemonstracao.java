package bo;

import exception.GraphyteException;
import vo.Administrador;
import vo.Turma;

import java.time.Year;

public class DadosDeDemonstracao {
    public static final String SENHA_PADRAO = "123456";

    private final UsuarioBO usuarioBO;
    private final TurmaBO turmaBO;
    private final WorkerBO workerBO;

    public DadosDeDemonstracao(UsuarioBO usuarioBO, TurmaBO turmaBO, WorkerBO workerBO) {
        this.usuarioBO = usuarioBO;
        this.turmaBO = turmaBO;
        this.workerBO = workerBO;
    }

    public void criar(Administrador administrador, boolean modoSimulado) throws GraphyteException {
        Turma turma = turmaBO.cadastrar(administrador, "2º ano A", Year.now().getValue());
        usuarioBO.cadastrar(administrador, "ALUNO", "Ana Souza", "ana", SENHA_PADRAO, turma.getId());
        usuarioBO.cadastrar(administrador, "ALUNO", "Caio Melo", "caio", SENHA_PADRAO, turma.getId());
        usuarioBO.cadastrar(administrador, "PROFESSOR", "Bruno Lima", "bruno", SENHA_PADRAO, null);
        if (modoSimulado) {
            workerBO.cadastrar(administrador, "PC 01", "lab-pc01", null, null);
            workerBO.cadastrar(administrador, "PC 02", "lab-pc02", null, null);
            workerBO.cadastrar(administrador, "PC 03", "lab-pc03", null, null);
        } else {
            workerBO.cadastrar(administrador, "Este PC", "127.0.0.1", null, null);
        }
    }
}
