import balanceamento.EstrategiaFactory;
import bo.ConversaBO;
import bo.Coordenador;
import bo.DadosDeDemonstracao;
import bo.ModeloBO;
import bo.ObservadorDeWorker;
import bo.PedidoBO;
import bo.UsuarioBO;
import bo.WorkerBO;
import config.ConexaoBanco;
import config.Configuracao;
import config.InicializadorBanco;
import dao.ConversaDAO;
import dao.PedidoDAO;
import dao.PreferenciaDAO;
import dao.UsuarioDAO;
import dao.WorkerDAO;
import exception.DadosInvalidosException;
import exception.GraphyteException;
import exception.PersistenciaException;
import provedor.ProvedorIA;
import provedor.ProvedorIAFactory;
import view.RegistroDeEventos;
import view.ServidorWeb;
import view.Servicos;
import view.Tela;
import view.TelaTerminal;
import view.janela.TelaJanela;
import vo.Administrador;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.BindException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        List<String> argumentos = new ArrayList<>(List.of(args));
        boolean semJanela = argumentos.remove("--terminal") || GraphicsEnvironment.isHeadless();
        Path arquivoConfiguracao = Path.of(argumentos.isEmpty() ? "graphyte.properties" : argumentos.get(0));
        Tela tela = semJanela ? new TelaTerminal() : new TelaJanela();
        try {
            Configuracao configuracao = Configuracao.carregar(arquivoConfiguracao);

            ConexaoBanco conexao = new ConexaoBanco(configuracao.getBancoUrl(), configuracao.getBancoUsuario(),
                    configuracao.getBancoSenha());
            new InicializadorBanco(conexao).criarTabelas();

            UsuarioDAO usuarioDAO = new UsuarioDAO(conexao);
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

            UsuarioBO usuarioBO = new UsuarioBO(usuarioDAO);
            WorkerBO workerBO = new WorkerBO(workerDAO, coordenador,
                    configuracao.getCapacidadePorWorker());
            ConversaBO conversaBO = new ConversaBO(new ConversaDAO(conexao), pedidoDAO);
            PedidoBO pedidoBO = new PedidoBO(pedidoDAO, conversaBO, coordenador);
            ModeloBO modeloBO = new ModeloBO(new PreferenciaDAO(conexao), coordenador);

            Administrador administrador = Administrador.doPrograma();
            modeloBO.carregarSalvo();
            workerBO.carregarNoCoordenador();
            prepararPrimeiroUso(administrador, configuracao, usuarioBO, workerBO);

            int porta = configuracao.getPortaServidor();
            ServidorWeb servidor = new ServidorWeb(porta, usuarioBO, pedidoBO, conversaBO, eventos);
            coordenador.iniciarMonitor(configuracao.getIntervaloMonitorSegundos());
            servidor.iniciar();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                servidor.parar();
                coordenador.encerrar();
            }));

            System.out.println("Provedor: " + provedor.getNome() + ", modelo: " + provedor.getModelo());
            tela.mostrarNoAr(enderecosDaRede(porta), new Servicos(administrador, usuarioBO, workerBO,
                    pedidoBO, modeloBO, coordenador, eventos));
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

    private static void prepararPrimeiroUso(Administrador administrador, Configuracao configuracao,
                                            UsuarioBO usuarioBO, WorkerBO workerBO)
            throws GraphyteException {
        boolean bancoVazio = usuarioBO.listar(administrador).isEmpty()
                && workerBO.listar(administrador).isEmpty();
        if (!bancoVazio || !configuracao.isDadosDemonstracao()) {
            return;
        }
        boolean simulado = configuracao.getProvedor().equals("simulado");
        new DadosDeDemonstracao(usuarioBO, workerBO).criar(administrador, simulado);
        System.out.println("Primeiro uso: criados os usuários 'user1', 'user2' e 'user3'. A senha é igual ao login.");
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
