import balanceamento.EstrategiaFactory;
import bo.Coordenador;
import bo.DadosDeDemonstracao;
import bo.ObservadorDeWorker;
import bo.PedidoBO;
import bo.TurmaBO;
import bo.UsuarioBO;
import bo.WorkerBO;
import config.ConexaoBanco;
import config.Configuracao;
import config.InicializadorBanco;
import dao.PedidoDAO;
import dao.TurmaDAO;
import dao.UsuarioDAO;
import dao.WorkerDAO;
import exception.DadosInvalidosException;
import exception.GraphyteException;
import exception.PersistenciaException;
import provedor.ProvedorIA;
import provedor.ProvedorIAFactory;
import view.RegistroDeEventos;
import view.ServidorWeb;
import view.Tela;
import view.TelaJanela;
import view.TelaTerminal;
import vo.Administrador;

import java.io.IOException;
import java.net.BindException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Main {

    public static void main(String[] args) {
        List<String> argumentos = new ArrayList<>(List.of(args));
        boolean comJanela = argumentos.remove("--janela");
        Path arquivoConfiguracao = Path.of(argumentos.isEmpty() ? "graphyte.properties" : argumentos.get(0));
        Tela tela = comJanela ? new TelaJanela() : new TelaTerminal();
        try {
            Configuracao configuracao = Configuracao.carregar(arquivoConfiguracao);

            ConexaoBanco conexao = new ConexaoBanco(configuracao.getBancoUrl(), configuracao.getBancoUsuario(),
                    configuracao.getBancoSenha());
            new InicializadorBanco(conexao).criarTabelas();

            UsuarioDAO usuarioDAO = new UsuarioDAO(conexao);
            TurmaDAO turmaDAO = new TurmaDAO(conexao);
            WorkerDAO workerDAO = new WorkerDAO(conexao);
            PedidoDAO pedidoDAO = new PedidoDAO(conexao);

            ProvedorIA provedor = ProvedorIAFactory.criar(configuracao);
            Coordenador coordenador = new Coordenador(provedor,
                    EstrategiaFactory.criar(configuracao.getBalanceamento()));
            RegistroDeEventos eventos = new RegistroDeEventos();
            coordenador.adicionarObservador(eventos);
            if (tela instanceof ObservadorDeWorker observador) {
                coordenador.adicionarObservador(observador);
            }

            UsuarioBO usuarioBO = new UsuarioBO(usuarioDAO, turmaDAO);
            TurmaBO turmaBO = new TurmaBO(turmaDAO, usuarioDAO);
            WorkerBO workerBO = new WorkerBO(workerDAO, coordenador,
                    configuracao.getCapacidadePorWorker());
            PedidoBO pedidoBO = new PedidoBO(pedidoDAO, coordenador);

            prepararPrimeiroUso(configuracao, usuarioBO, turmaBO, workerBO);
            workerBO.carregarNoCoordenador();

            int porta = configuracao.getPortaServidor();
            ServidorWeb servidor = new ServidorWeb(porta, usuarioBO, turmaBO, workerBO, pedidoBO, coordenador, eventos);
            coordenador.iniciarMonitor(configuracao.getIntervaloMonitorSegundos());
            servidor.iniciar();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                servidor.parar();
                coordenador.encerrar();
            }));

            System.out.println("Provedor: " + provedor.getNome() + ", modelo: " + provedor.getModelo());
            tela.mostrarNoAr(enderecosDaRede(porta));
        } catch (PersistenciaException e) {
            tela.mostrarErro("Problema com o banco de dados: " + e.getMessage()
                    + "\nConfira se o PostgreSQL está ligado e os dados em " + arquivoConfiguracao + ".");
        } catch (DadosInvalidosException e) {
            tela.mostrarErro("Configuração inválida: " + e.getMessage());
        } catch (GraphyteException e) {
            tela.mostrarErro("Não foi possível preparar os dados iniciais: " + e.getMessage());
        } catch (BindException e) {
            tela.mostrarErro("O Graphyte já está aberto neste PC. Feche o outro antes de abrir de novo.");
        } catch (IOException e) {
            tela.mostrarErro("Não foi possível abrir o servidor web: " + e.getMessage());
        }
    }

    private static void prepararPrimeiroUso(Configuracao configuracao, UsuarioBO usuarioBO, TurmaBO turmaBO,
                                            WorkerBO workerBO) throws GraphyteException {
        Optional<Administrador> administrador = usuarioBO.criarAdministradorInicialSeNecessario();
        if (administrador.isEmpty()) {
            return;
        }
        System.out.println("Primeiro uso: criado o usuário '" + UsuarioBO.LOGIN_ADMIN_INICIAL + "' com a senha '"
                + UsuarioBO.SENHA_ADMIN_INICIAL + "'. Troque a senha no painel.");
        if (configuracao.isDadosDemonstracao()) {
            boolean simulado = configuracao.getProvedor().equals("simulado");
            new DadosDeDemonstracao(usuarioBO, turmaBO, workerBO).criar(administrador.get(), simulado);
            System.out.println("Dados de demonstração criados: alunos 'ana' e 'caio', professor 'bruno' (senha "
                    + DadosDeDemonstracao.SENHA_PADRAO + ")" + (simulado ? " e 3 computadores fictícios."
                    : " e o computador 'Este PC' (Ollama em 127.0.0.1)."));
        }
    }

    private static List<String> enderecosDaRede(int porta) {
        List<String> enderecos = new ArrayList<>();
        try {
            for (NetworkInterface placa : NetworkInterface.networkInterfaces().toList()) {
                if (!placa.isUp() || placa.isLoopback() || placa.getName().matches("(docker|br-|veth).*")) {
                    continue;
                }
                for (InetAddress endereco : placa.inetAddresses().toList()) {
                    if (endereco instanceof Inet4Address) {
                        enderecos.add("http://" + endereco.getHostAddress() + ":" + porta);
                    }
                }
            }
        } catch (SocketException e) {
            System.err.println("Não foi possível listar os endereços de rede: " + e.getMessage());
        }
        enderecos.add("http://localhost:" + porta);
        return enderecos;
    }
}
