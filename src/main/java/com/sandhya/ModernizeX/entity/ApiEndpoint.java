package com.sandhya.ModernizeX.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "api_endpoints")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiEndpoint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "analysis_run_id", nullable = false)
    private Long analysisRunId;

    @Column(nullable = false)
    private String path;

    @Column(name = "http_method", nullable = false)
    private String httpMethod;

    @Column(name = "controller_class", nullable = false)
    private String controllerClass;

    @Column(name = "method_name", nullable = false)
    private String methodName;

    @Column(name = "request_type")
    private String requestType;

    @Column(name = "response_type")
    private String responseType;

    @Column(name = "source_reference", nullable = false)
    private String sourceReference;
}
