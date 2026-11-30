package com.fleetmanager.repository;

import com.fleetmanager.converter.CryptoConverter;
import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeStatus;
import com.fleetmanager.service.EncryptionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = "FLEET_CREDENTIAL_KEY=0123456789abcdef0123456789abcdef")
@Import({EncryptionService.class, CryptoConverter.class})
class NodeCredentialEncryptionTest {

    @Autowired
    private NodeRepository nodeRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void sshCredentialShouldBeEncryptedInDatabase() {
        String rawCredential = "superSecretPassword";

        Node node = new Node();
        node.setNodeId("node-" + UUID.randomUUID().toString().substring(0, 8));
        node.setHostname("test-node");
        node.setIpAddress("192.168.1.50");
        node.setStatus(NodeStatus.ONLINE);
        node.setSshCredential(rawCredential);

        Node savedNode = nodeRepository.saveAndFlush(node);

        assertNotNull(savedNode.getId());
        assertEquals(rawCredential, savedNode.getSshCredential(), "In-memory credential should remain plaintext");

        String dbValue = jdbcTemplate.queryForObject(
                "SELECT ssh_credential FROM nodes WHERE id = ?",
                String.class,
                savedNode.getId()
        );

        assertNotNull(dbValue);
        assertNotEquals(rawCredential, dbValue, "Database value must not be plaintext");
    }
}
