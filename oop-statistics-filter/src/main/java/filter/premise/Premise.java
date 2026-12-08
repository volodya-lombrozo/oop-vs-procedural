package filter.premise;

/**
 * A condition on the numbers that the build generates for the paper, on which a sentence
 * of the paper rests, so that the build fails instead of printing words that the numbers no
 * longer support.
 */
public interface Premise {

    void affirm();
}
