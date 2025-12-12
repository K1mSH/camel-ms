package com.gims.camel.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 테스트용 카운터 테이블
 * 프로시저 동작 테스트에 사용
 */
@Entity
@Table(name = "TEST_COUNTER_TB")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestCounterEntity {

    @Id
    @Column(name = "COUNTER_ID", length = 50)
    private String counterId;

    @Column(name = "COUNTER_NAME", length = 200)
    private String counterName;

    @Column(name = "COUNTER_VALUE")
    @Builder.Default
    private Integer counterValue = 0;

    @Column(name = "LAST_UPDATED_BY", length = 100)
    private String lastUpdatedBy;

    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    @UpdateTimestamp
    @Column(name = "UPD_DT")
    private LocalDateTime updDt;
}
