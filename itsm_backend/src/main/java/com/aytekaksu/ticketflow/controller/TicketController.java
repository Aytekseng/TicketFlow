package com.aytekaksu.ticketflow.controller;

import com.aytekaksu.ticketflow.dto.request.CommentRequest;
import com.aytekaksu.ticketflow.dto.request.CreateTicketRequest;
import com.aytekaksu.ticketflow.dto.request.UpdateTicketRequest;
import com.aytekaksu.ticketflow.dto.request.WorklogRequest;
import com.aytekaksu.ticketflow.dto.response.ApiResponse;
import com.aytekaksu.ticketflow.dto.response.CommentResponse;
import com.aytekaksu.ticketflow.dto.response.TicketResponse;
import com.aytekaksu.ticketflow.dto.response.WorklogResponse;
import com.aytekaksu.ticketflow.search.TicketSearchService;
import com.aytekaksu.ticketflow.service.CommentService;
import com.aytekaksu.ticketflow.service.TicketService;
import com.aytekaksu.ticketflow.service.WorklogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {
    private final TicketService ticketService;
    private final CommentService commentService;
    private final WorklogService worklogService;
    private final TicketSearchService ticketSearchService;

    @PreAuthorize("hasAnyRole('ITSM_USER','ITSM_AGENT', 'ITSM_MANAGER', 'ITSM_ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<TicketResponse>>> getAllTickets(){
        return ResponseEntity.ok(ApiResponse.success(ticketService.getAllTickets(),"Biletler başarıyla listelendi!"));
    }

    @PreAuthorize("hasAnyRole('ITSM_USER','ITSM_AGENT', 'ITSM_MANAGER', 'ITSM_ADMIN')")
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<TicketResponse>>> searchTickets(@RequestParam("q") String query){
        List<TicketResponse> results = ticketSearchService.search(query);
        return ResponseEntity.ok(ApiResponse.success(results, results.size() + " bilet bulundu."));
    }

    @PreAuthorize("hasAnyRole('ITSM_USER', 'ITSM_AGENT', 'ITSM_MANAGER', 'ITSM_ADMIN')")
    @GetMapping("/{uuid}")
    public ResponseEntity<ApiResponse<TicketResponse>> getTicketByUuid(@PathVariable String uuid){
        return ResponseEntity.ok(ApiResponse.success(ticketService.getTicketByUuid(uuid),"Bilet başarıyla listelendi, ID: " + uuid));
    }

    @PreAuthorize("hasAnyRole('ITSM_USER', 'ITSM_AGENT', 'ITSM_MANAGER', 'ITSM_ADMIN')")
    @PostMapping("/create")
    public ResponseEntity<ApiResponse<TicketResponse>> createTicket(@Valid @RequestBody CreateTicketRequest request){
        if(request == null)
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        return new ResponseEntity<>(ApiResponse.success(ticketService.createTicket(request),"Bilet başarıyla oluşturuldu!"),HttpStatus.CREATED);
    }

    @PreAuthorize("hasAnyRole('ITSM_USER', 'ITSM_AGENT', 'ITSM_MANAGER', 'ITSM_ADMIN')")
    @PutMapping("/update/{uuid}")
    public ResponseEntity<ApiResponse<TicketResponse>> updateTicket(@PathVariable String uuid, @Valid @RequestBody UpdateTicketRequest request){
        if(uuid.isEmpty())
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        return new ResponseEntity<>(ApiResponse.success(ticketService.updateTicket(uuid,request),"Bilet başarıyla güncellendi, ID: " + uuid),HttpStatus.OK);
    }

    // Soft delete: the ticket stays in the database with status CANCELLED (owner or admin only, checked in the service)
    @PreAuthorize("hasAnyRole('ITSM_USER', 'ITSM_AGENT', 'ITSM_MANAGER', 'ITSM_ADMIN')")
    @PutMapping("/{uuid}/cancel")
    public ResponseEntity<ApiResponse<TicketResponse>> cancelTicket(@PathVariable String uuid){
        return ResponseEntity.ok(ApiResponse.success(ticketService.cancelTicket(uuid),"Bilet iptal edildi, ID: " + uuid));
    }

    @PreAuthorize("hasAnyRole('ITSM_USER', 'ITSM_AGENT', 'ITSM_MANAGER', 'ITSM_ADMIN')")
    @GetMapping("/{uuid}/comments")
    public ResponseEntity<ApiResponse<List<CommentResponse>>> getTicketComments(@PathVariable String uuid){
        return ResponseEntity.ok(ApiResponse.success(commentService.getCommentsByTicketUuid(uuid),"Bilet yorumları başarıyla getirildi!"));
    }

    @PreAuthorize("hasAnyRole('ITSM_USER', 'ITSM_AGENT', 'ITSM_MANAGER', 'ITSM_ADMIN')")
    @PostMapping("/{uuid}/comments")
    public ResponseEntity<ApiResponse<CommentResponse>> addCommentToTicket(@PathVariable String uuid, @Valid @RequestBody CommentRequest request){
        return new ResponseEntity<>(ApiResponse.success(commentService.addCommentToTicket(uuid,request),"Yorum başarıyla Eklendi!"),HttpStatus.CREATED);
    }

    @PreAuthorize("hasAnyRole('ITSM_ADMIN', 'ITSM_MANAGER', 'ITSM_AGENT', 'ITSM_USER')")
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable Long commentId){
        commentService.deleteComment(commentId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyRole('ITSM_AGENT','ITSM_MANAGER','ITSM_ADMIN')")
    @GetMapping("/{uuid}/worklogs")
    public ResponseEntity<ApiResponse<List<WorklogResponse>>> getWorklogs(@PathVariable String uuid){
        return ResponseEntity.ok(ApiResponse.success(worklogService.getWorklogsByTicketUuid(uuid),"Bilet eforları başarıyla getirildi!"));
    }

    @PreAuthorize("hasAnyRole('ITSM_AGENT', 'ITSM_MANAGER', 'ITSM_ADMIN')")
    @PostMapping("{uuid}/worklogs")
    public ResponseEntity<ApiResponse<WorklogResponse>> addWorklogToTicket(@PathVariable String uuid, @Valid @RequestBody WorklogRequest request){
        return new ResponseEntity<>(ApiResponse.success(worklogService.addWorklogToTicket(uuid,request),"Efor başarıyla oluşturuldu!"),HttpStatus.CREATED);
    }

    @PreAuthorize("hasRole('ITSM_AGENT')")
    @PutMapping("{uuid}/claim")
    public ResponseEntity<ApiResponse<TicketResponse>> claimTicket(@PathVariable String uuid){
        return ResponseEntity.ok(ApiResponse.success(ticketService.claimTicket(uuid),"Bileti başarıyla üstünüze aldınız!"));
    }

    @PreAuthorize("hasRole('ITSM_MANAGER')")
    @PutMapping("{uuid}/assign/{agentId}")
    public ResponseEntity<ApiResponse<TicketResponse>> assignTicket(@PathVariable String uuid,@PathVariable Long agentId){
        return ResponseEntity.ok(ApiResponse.success(ticketService.assignTicket(uuid,agentId),"Bilet başarıyla destek uzmanına atandı! ID: " + agentId));
    }
}

