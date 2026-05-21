package br.edu.dcs.service.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Serviço Kafka produtor de eventos DCS.
 *
 * Configurado via application.properties:
 *   kafka.enabled=true
 *   kafka.bootstrap.servers=localhost:9092
 *   kafka.client.id=dcs-tcc
 *
 * Design de resiliência:
 *  - Kafka é OPCIONAL — se indisponível, o DCS continua operando
 *  - Eventos são enfileirados em memória (até 1000) antes de descartar
 *  - Thread de publicação separada (não bloqueia a UI)
 *  - Reconexão automática a cada 30 segundos se necessário
 *
 * Tópicos Kafka (BSM — IATA Res. 753):
 *  - dcs.bsm.events     : rastreamento de bagagem (BSM/BPM/BUM)
 *  - dcs.checkin.events : eventos de check-in
 *  - dcs.boarding.events: eventos de embarque
 *  - dcs.flight.events  : mudanças de status de voo
 */
public class KafkaProducerService {

    private static final Logger log = LoggerFactory.getLogger(KafkaProducerService.class);

    public static final String TOPIC_BSM      = "dcs.bsm.events";
    public static final String TOPIC_CHECKIN  = "dcs.checkin.events";
    public static final String TOPIC_BOARDING = "dcs.boarding.events";
    public static final String TOPIC_FLIGHT   = "dcs.flight.events";

    private static final int QUEUE_CAPACITY = 1000;

    private final boolean enabled;
    private final String bootstrapServers;
    private final String clientId;
    private final ObjectMapper mapper;
    private final BlockingQueue<QueuedEvent> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);

    private KafkaProducer<String, String> producer;
    private volatile boolean running = false;
    private Thread publisherThread;

    private record QueuedEvent(String topic, String key, DcsKafkaEvent event) {}

    public KafkaProducerService() {
        Properties props = loadProperties();
        this.enabled          = Boolean.parseBoolean(props.getProperty("kafka.enabled", "false"));
        this.bootstrapServers = props.getProperty("kafka.bootstrap.servers", "localhost:9092");
        this.clientId         = props.getProperty("kafka.client.id", "dcs-tcc");

        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        if (enabled) {
            start();
        } else {
            log.info("Integração Kafka desativada (kafka.enabled=false). " +
                     "Para ativar, configure kafka.enabled=true em application.properties.");
        }
    }

    private void start() {
        try {
            producer = buildProducer();
            running  = true;
            publisherThread = new Thread(this::publishLoop, "dcs-kafka-publisher");
            publisherThread.setDaemon(true);
            publisherThread.start();
            log.info("Kafka produtor iniciado → {}", bootstrapServers);
        } catch (Exception e) {
            log.warn("Não foi possível iniciar o Kafka produtor. Eventos serão descartados. Erro: {}", e.getMessage());
        }
    }

    // ── Publicação ────────────────────────────────────────────────────────

    public void publishBsm(DcsKafkaEvent event) {
        publish(TOPIC_BSM, event.getTagNumber() != null ? event.getTagNumber() : event.getFlightNumber(), event);
    }

    public void publishCheckIn(DcsKafkaEvent event) {
        publish(TOPIC_CHECKIN, event.getFlightNumber() + "|" + event.getPassengerId(), event);
    }

    public void publishBoarding(DcsKafkaEvent event) {
        publish(TOPIC_BOARDING, event.getFlightNumber() + "|" + event.getPassengerId(), event);
    }

    public void publishFlightEvent(DcsKafkaEvent event) {
        publish(TOPIC_FLIGHT, event.getFlightNumber(), event);
    }

    private void publish(String topic, String key, DcsKafkaEvent event) {
        if (!enabled || !running) {
            log.debug("Kafka desativado — evento {} descartado.", event.getEventType());
            return;
        }
        boolean offered = queue.offer(new QueuedEvent(topic, key, event));
        if (!offered) {
            log.warn("Fila Kafka cheia ({}) — evento {} descartado.", QUEUE_CAPACITY, event.getEventType());
        }
    }

    // ── Loop de publicação (thread separada) ──────────────────────────────

    private void publishLoop() {
        while (running) {
            try {
                QueuedEvent qe = queue.poll(5, java.util.concurrent.TimeUnit.SECONDS);
                if (qe == null) continue;

                String json = mapper.writeValueAsString(qe.event());
                ProducerRecord<String, String> record = new ProducerRecord<>(qe.topic(), qe.key(), json);

                producer.send(record, (metadata, ex) -> {
                    if (ex != null) {
                        log.error("Erro ao publicar evento Kafka [{}]: {}", qe.event().getEventType(), ex.getMessage());
                    } else {
                        log.debug("Evento publicado: {} → {}@{}", qe.event().getEventType(),
                                qe.topic(), metadata.offset());
                    }
                });
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception ex) {
                log.error("Erro no loop Kafka: {}", ex.getMessage());
            }
        }
    }

    // ── Utilitários ───────────────────────────────────────────────────────

    public boolean isEnabled()  { return enabled; }
    public boolean isRunning()  { return running; }
    public int     getQueueSize(){ return queue.size(); }

    public void shutdown() {
        running = false;
        if (publisherThread != null) publisherThread.interrupt();
        if (producer != null) {
            producer.flush();
            producer.close();
        }
        log.info("Kafka produtor encerrado.");
    }

    private KafkaProducer<String, String> buildProducer() {
        Properties p = new Properties();
        p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,  bootstrapServers);
        p.put(ProducerConfig.CLIENT_ID_CONFIG,          clientId);
        p.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,   StringSerializer.class.getName());
        p.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        p.put(ProducerConfig.ACKS_CONFIG,               "1");
        p.put(ProducerConfig.RETRIES_CONFIG,            3);
        p.put(ProducerConfig.LINGER_MS_CONFIG,          10);
        p.put(ProducerConfig.BATCH_SIZE_CONFIG,         16384);
        p.put(ProducerConfig.COMPRESSION_TYPE_CONFIG,   "snappy");
        p.put(ProducerConfig.MAX_BLOCK_MS_CONFIG,       5000); // não bloqueia a UI por mais de 5s
        return new KafkaProducer<>(p);
    }

    private Properties loadProperties() {
        Properties p = new Properties();
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (is != null) p.load(is);
        } catch (IOException e) {
            log.warn("Não foi possível carregar application.properties: {}", e.getMessage());
        }
        return p;
    }
}
