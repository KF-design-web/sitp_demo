package com.example.sitp.payment.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReceiptFileStoreTest {

    @TempDir
    Path tempDir;

    private MockMultipartFile receipt() {
        return new MockMultipartFile("receipt", "proof.pdf", "application/pdf",
                "receipt-bytes".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void diskSave_writesUnderReceipts_andOpenReturnsTheSameBytes() throws Exception {
        ReceiptFileStore store = new ReceiptFileStore(tempDir, null, "bucket");

        String reference = store.save(receipt());

        assertThat(reference).startsWith("receipts/").endsWith("proof.pdf");
        ReceiptFileStore.StoredReceipt opened = store.open(reference);
        assertThat(opened.contentType()).isEqualTo("application/pdf");
        assertThat(opened.resource().getInputStream().readAllBytes())
                .isEqualTo("receipt-bytes".getBytes(StandardCharsets.UTF_8));
        assertThat(Files.exists(tempDir.resolve(Path.of(reference).getFileName().toString()))).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void s3Save_usesTheReceiptsPrefix_andOpenReadsItBack() throws Exception {
        S3Client client = mock(S3Client.class);
        byte[] stored = "s3-receipt".getBytes(StandardCharsets.UTF_8);
        when(client.getObjectAsBytes(any(Consumer.class))).thenReturn(
                ResponseBytes.fromByteArray(GetObjectResponse.builder()
                        .contentType("application/pdf")
                        .build(), stored));
        ReceiptFileStore store = new ReceiptFileStore(tempDir, client, "sitp-dev");

        String reference = store.save(receipt());

        ArgumentCaptor<Consumer<PutObjectRequest.Builder>> put = ArgumentCaptor.forClass(Consumer.class);
        verify(client).putObject(put.capture(), any(RequestBody.class));
        PutObjectRequest.Builder request = PutObjectRequest.builder();
        put.getValue().accept(request);
        assertThat(request.build().bucket()).isEqualTo("sitp-dev");
        assertThat(request.build().key()).isEqualTo(reference).startsWith("receipts/");

        ReceiptFileStore.StoredReceipt opened = store.open(reference);
        assertThat(opened.contentType()).isEqualTo("application/pdf");
        assertThat(opened.resource().getInputStream().readAllBytes()).isEqualTo(stored);
    }

    @Test
    @SuppressWarnings("unchecked")
    void s3SaveFailure_answers502_withAReadableMessage() {
        S3Client client = mock(S3Client.class);
        when(client.putObject(any(Consumer.class), any(RequestBody.class)))
                .thenThrow(SdkClientException.create("storage down"));
        ReceiptFileStore store = new ReceiptFileStore(tempDir, client, "sitp-dev");

        assertThatThrownBy(() -> store.save(receipt()))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Receipt storage is unavailable.");
    }

    @Test
    @SuppressWarnings("unchecked")
    void whenStorageIsOn_aLegacyDiskFile_isStillReadFromDisk() throws Exception {
        Files.createDirectories(tempDir);
        Files.writeString(tempDir.resolve("old-proof.png"), "legacy-bytes");
        S3Client client = mock(S3Client.class);
        ReceiptFileStore store = new ReceiptFileStore(tempDir, client, "sitp-dev");

        ReceiptFileStore.StoredReceipt opened = store.open("receipts/old-proof.png");

        assertThat(opened.resource().getInputStream().readAllBytes())
                .isEqualTo("legacy-bytes".getBytes(StandardCharsets.UTF_8));
        verify(client, never()).getObjectAsBytes(any(Consumer.class));
    }
}
