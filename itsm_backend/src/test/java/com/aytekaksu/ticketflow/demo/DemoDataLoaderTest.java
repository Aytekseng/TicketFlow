package com.aytekaksu.ticketflow.demo;

import com.aytekaksu.ticketflow.repository.CommentRepository;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.TicketRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.repository.WorklogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

class DemoDataLoaderTest {

    UserRepository userRepository = mock(UserRepository.class);
    ProductRepository productRepository = mock(ProductRepository.class);
    TicketRepository ticketRepository = mock(TicketRepository.class);
    CommentRepository commentRepository = mock(CommentRepository.class);
    WorklogRepository worklogRepository = mock(WorklogRepository.class);
    JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    DemoDataLoader loader = new DemoDataLoader(userRepository, productRepository, ticketRepository,
            commentRepository, worklogRepository, jdbcTemplate);

    @Test void existingUsers_nothingIsWritten() {
        when(userRepository.count()).thenReturn(1L);

        loader.run(null);

        verify(userRepository, never()).save(any());
        verifyNoInteractions(productRepository, commentRepository, worklogRepository, jdbcTemplate);
    }

    @Test void existingTickets_nothingIsWritten() {
        when(ticketRepository.count()).thenReturn(9L);

        loader.run(null);

        verify(userRepository, never()).save(any());
        verify(ticketRepository, never()).saveAndFlush(any());
        verifyNoInteractions(productRepository, jdbcTemplate);
    }
}
