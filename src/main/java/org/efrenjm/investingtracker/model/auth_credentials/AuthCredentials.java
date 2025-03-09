package org.efrenjm.investingtracker.model.auth_credentials;

import lombok.*;
import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.model.profile.Profile;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;


@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter
@Builder
@ToString
@Document(collection = "auth_credentials")
public class AuthCredentials implements UserDetails {
    @Id
    @Field("_id")
    private ObjectId id;

    private String username;

    private String email;

    @Field("phone_number")
    private String phoneNumber;

    private String password;

    @DocumentReference
    private Profile profile;

    private boolean active = false;

    private String verificationToken;

    private Date tokenExpiration;

    private Set<GrantedAuthority> roles = new HashSet<GrantedAuthority>();

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles;
    }

    @Override
    public boolean isAccountNonExpired() {
        return active;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return active;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
