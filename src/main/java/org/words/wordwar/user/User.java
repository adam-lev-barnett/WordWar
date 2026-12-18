package org.words.wordwar.user;

import org.words.wordwar.game.Game;
import jakarta.persistence.*;
import org.words.wordwar.player.GameRecord;
import org.words.wordwar.player.Player;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Usernames are how players are found, so two users can't share one even if they sign up at the same moment
    @Column(nullable = false, unique = true)
    private String username;
    private String password;

    @Embedded
    private GameRecord record;

    @ManyToMany
    @JoinTable(name = "user_active_games")
    private Set<Game> activeGames;

    @OneToMany(
            mappedBy = "user",
            cascade = CascadeType.ALL,
            fetch=FetchType.LAZY,
            orphanRemoval = true
    )
    private Set<Player> players;

    public User() {}

    public User(String username, String password) {
        this.username = username;
        this.password = password;
        this.record = new GameRecord();
        this.activeGames = new HashSet<>();
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public Set<Game> getActiveGames() {
        return activeGames;
    }

    public void setActiveGames(Set<Game> activeGames) {
        this.activeGames = activeGames;
    }

    public GameRecord getRecord() {
        return this.record;
    }

    public String  getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }




}
