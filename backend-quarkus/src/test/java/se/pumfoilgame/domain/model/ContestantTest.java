package se.pumfoilgame.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests för Contestant entity.
 */
@DisplayName("Contestant Entity Tests")
class ContestantTest {

    @Test
    @DisplayName("Ska skapa Contestant med giltiga värden")
    void should_createContestant_when_validValues() {
        // Given
        String email = "test@example.com";
        String name = "Test User";

        // When
        Contestant contestant = new Contestant(email, name);

        // Then
        assertThat(contestant.getEmail()).isEqualTo(email);
        assertThat(contestant.getName()).isEqualTo(name);
    }

    @Test
    @DisplayName("Ska trimma email och name vid skapande")
    void should_trimValues_when_creatingContestant() {
        // Given
        String email = "  test@example.com  ";
        String name = "  Test User  ";

        // When
        Contestant contestant = new Contestant(email, name);

        // Then
        assertThat(contestant.getEmail()).isEqualTo("test@example.com");
        assertThat(contestant.getName()).isEqualTo("Test User");
    }

    @Test
    @DisplayName("Ska kasta exception när email är null")
    void should_throwException_when_emailIsNull() {
        assertThatThrownBy(() -> new Contestant(null, "Test User"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Email cannot be null or blank");
    }

    @Test
    @DisplayName("Ska kasta exception när email är blank")
    void should_throwException_when_emailIsBlank() {
        assertThatThrownBy(() -> new Contestant("   ", "Test User"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Email cannot be null or blank");
    }

    @Test
    @DisplayName("Ska kasta exception när email är tom sträng")
    void should_throwException_when_emailIsEmpty() {
        assertThatThrownBy(() -> new Contestant("", "Test User"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Email cannot be null or blank");
    }

    @Test
    @DisplayName("Ska kasta exception när name är null")
    void should_throwException_when_nameIsNull() {
        assertThatThrownBy(() -> new Contestant("test@example.com", null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Name cannot be null or blank");
    }

    @Test
    @DisplayName("Ska kasta exception när name är blank")
    void should_throwException_when_nameIsBlank() {
        assertThatThrownBy(() -> new Contestant("test@example.com", "   "))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Name cannot be null or blank");
    }

    @Test
    @DisplayName("Ska kasta exception när name är tom sträng")
    void should_throwException_when_nameIsEmpty() {
        assertThatThrownBy(() -> new Contestant("test@example.com", ""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Name cannot be null or blank");
    }

    @Test
    @DisplayName("Två Contestants med samma email ska vara lika (identity equality)")
    void should_beEqual_when_sameEmail() {
        // Given
        Contestant contestant1 = new Contestant("test@example.com", "Name One");
        Contestant contestant2 = new Contestant("test@example.com", "Name Two");

        // Then
        assertThat(contestant1).isEqualTo(contestant2);
        assertThat(contestant1.hashCode()).isEqualTo(contestant2.hashCode());
    }

    @Test
    @DisplayName("Två Contestants med olika email ska inte vara lika")
    void should_notBeEqual_when_differentEmail() {
        // Given
        Contestant contestant1 = new Contestant("test1@example.com", "Same Name");
        Contestant contestant2 = new Contestant("test2@example.com", "Same Name");

        // Then
        assertThat(contestant1).isNotEqualTo(contestant2);
    }

    @Test
    @DisplayName("Contestant ska vara lika med sig själv")
    void should_beEqual_when_sameInstance() {
        // Given
        Contestant contestant = new Contestant("test@example.com", "Test User");

        // Then
        assertThat(contestant).isEqualTo(contestant);
    }

    @Test
    @DisplayName("Contestant ska inte vara lika med null")
    void should_notBeEqual_when_null() {
        // Given
        Contestant contestant = new Contestant("test@example.com", "Test User");

        // Then
        assertThat(contestant).isNotEqualTo(null);
    }

    @Test
    @DisplayName("Contestant ska inte vara lika med objekt av annan typ")
    void should_notBeEqual_when_differentType() {
        // Given
        Contestant contestant = new Contestant("test@example.com", "Test User");
        String notAContestant = "test@example.com";

        // Then
        assertThat(contestant).isNotEqualTo(notAContestant);
    }

    @Test
    @DisplayName("withName ska skapa ny instans med uppdaterat namn")
    void should_createNewInstance_when_withName() {
        // Given
        Contestant original = new Contestant("test@example.com", "Original Name");

        // When
        Contestant updated = original.withName("Updated Name");

        // Then
        assertThat(updated.getEmail()).isEqualTo(original.getEmail());
        assertThat(updated.getName()).isEqualTo("Updated Name");
        assertThat(original.getName()).isEqualTo("Original Name"); // Original oförändrad
        assertThat(updated).isNotSameAs(original); // Olika instanser
        assertThat(updated).isEqualTo(original); // Men samma identity (email)
    }

    @Test
    @DisplayName("withName ska kasta exception för ogiltigt namn")
    void should_throwException_when_withNameInvalid() {
        // Given
        Contestant contestant = new Contestant("test@example.com", "Original Name");

        // Then
        assertThatThrownBy(() -> contestant.withName(""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Name cannot be null or blank");
    }

    @Test
    @DisplayName("toString ska returnera användbar representation")
    void should_returnUsefulString_when_toString() {
        // Given
        Contestant contestant = new Contestant("test@example.com", "Test User");

        // When
        String result = contestant.toString();

        // Then
        assertThat(result)
            .contains("Contestant")
            .contains("test@example.com")
            .contains("Test User");
    }
}
