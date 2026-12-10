package view.janela;

import bo.UsuarioBO;
import exception.GraphyteException;
import view.Servicos;
import vo.TipoUsuario;
import vo.Usuario;
import vo.UsuarioAvancado;
import vo.UsuarioComum;

import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.util.List;

public class AbaUsuarios extends AbaCadastro<Usuario> {
    private final Servicos servicos;

    public AbaUsuarios(Servicos servicos) {
        super("usuários", "novo usuário", "nome", "login", "tipo", "perguntas por dia");
        this.servicos = servicos;
        definirLarguras(260, 160, 150, 150);
    }

    @Override
    protected List<Usuario> buscar() throws GraphyteException {
        return servicos.usuarios().listar(servicos.administrador());
    }

    @Override
    protected Object[] montarLinha(Usuario usuario) {
        Object limite = usuario.getLimiteDiario() == Usuario.SEM_LIMITE ? "sem limite" : usuario.getLimiteDiario();
        return new Object[]{usuario.getNome(), usuario.getLogin(), descrever(usuario.getTipo()), limite};
    }

    @Override
    protected void cadastrar() {
        Formulario formulario = new Formulario(this, "Novo usuário");
        JComboBox<Opcao<TipoUsuario>> tipo = formulario.escolha("tipo", List.of(
                criarOpcao(TipoUsuario.COMUM, UsuarioComum.LIMITE_DIARIO),
                criarOpcao(TipoUsuario.AVANCADO, UsuarioAvancado.LIMITE_DIARIO)));
        JTextField nome = formulario.texto("nome completo", "");
        JTextField login = formulario.texto("login", "");
        JPasswordField senha = formulario.senha("senha (pelo menos " + UsuarioBO.TAMANHO_MINIMO_SENHA + " caracteres)");
        formulario.abrir(() -> servicos.usuarios().cadastrar(servicos.administrador(),
                Formulario.escolhido(tipo).name(), nome.getText(), login.getText(),
                new String(senha.getPassword())));
        atualizar();
    }

    @Override
    protected void editar(Usuario usuario) {
        Formulario formulario = new Formulario(this, "Editar usuário");
        JTextField nome = formulario.texto("nome completo", usuario.getNome());
        JTextField login = formulario.texto("login", usuario.getLogin());
        JPasswordField senha = formulario.senha("nova senha (em branco, mantém a atual)");
        formulario.abrir(() -> servicos.usuarios().atualizar(servicos.administrador(), usuario.getId(),
                nome.getText(), login.getText(), new String(senha.getPassword())));
        atualizar();
    }

    @Override
    protected void excluir(Usuario usuario) throws GraphyteException {
        servicos.usuarios().remover(servicos.administrador(), usuario.getId());
    }

    @Override
    protected String perguntaDeExclusao(Usuario usuario) {
        return "Excluir \"" + usuario.getNome() + "\"? As perguntas dessa pessoa também serão apagadas.";
    }

    private static Opcao<TipoUsuario> criarOpcao(TipoUsuario tipo, int limite) {
        return new Opcao<>(tipo, descrever(tipo) + " (" + limite + " perguntas por dia)");
    }

    private static String descrever(TipoUsuario tipo) {
        return switch (tipo) {
            case COMUM -> "comum";
            case AVANCADO -> "avançado";
            case ADMINISTRADOR -> "administrador";
        };
    }
}
