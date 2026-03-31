package com.btg.pactual.fondos.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "clients")
public class Client {
    @Id
    private String id;
    private String name;
    @Indexed(unique = true)
    private String email;
    private String phoneNumber;
    private Double balance;

    @JsonIgnore
    private String password;
    private Role role;
    @Builder.Default
    private Boolean active = true;
    @Builder.Default
    private Boolean bootstrapAdmin = false;
    @Builder.Default
    private List<String> activeSubscriptions = new ArrayList<>();
}
