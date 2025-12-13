@SpringBootTest
@ActiveProfiles("test")
class MessageIntegrationTest {

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    private Queue professorQueue;

    @Test
    void testSendAndReceiveMessage() {
        MessageDTO message = new MessageDTO();
        message.setSubject("Test Message");
        message.setContent("Hello Professor!");
        
        jmsTemplate.convertAndSend(professorQueue, message);
        
        // Verify message was processed
        // Add assertions based on your implementation
    }
}