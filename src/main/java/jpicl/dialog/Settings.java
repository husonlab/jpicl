package jpicl.dialog;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Backing model for the PICL settings dialog.
 * <p>
 * Defines the closed-set choice enums shown in the ChoiceBoxes and radio
 * buttons, the row type for the species/lineages TableView, and the scalar
 * parameters with sensible defaults from the mockup.
 * <p>
 * {@link #read(Path)} and {@link #write(Path)} use a simple {@code key = value}
 * format as a placeholder. Replace the bodies of those two methods with
 * PICL's real settings-file format once a sample is available — nothing else
 * in the controller needs to change.
 */
public class Settings {

	// =================================================================
	//  Enums for the three ChoiceBox<?> controls
	// =================================================================

	/**
	 * Substitution / coalescent model. PICL codes 1 = CIS, 2 = CIS+gamma,
	 * 3 = SNP, 4 = JC69 for gene trees, 5 = CIS/multilocus (MSC-JC69) with
	 * variable population size (Dhruv's model; theta is ignored, alpha and lambda are used).
	 */
	public enum Model {
		CIS(1, "Multilocus / CIS"),
		CIS_GAMMA(2, "Multilocus / CIS with gamma"),
		SNP(3, "SNP data"),
		JC69(4, "model for gene trees"),
		CIS_VARPOP(5, "Multilocus / CIS, variable population size (MSC-JC69)");

		private final int code;
		private final String displayName;

		Model(int code, String displayName) {
			this.code = code;
			this.displayName = displayName;
		}

		public int code() {
			return code;
		}

		public String displayName() {
			return displayName;
		}

		@Override
		public String toString() {
			return displayName;
		}

		public static Model fromCode(int code) {
			for (var v : values()) if (v.code == code) return v;
			throw new IllegalArgumentException("Unknown Model code: " + code);
		}
	}

	/**
	 * Branch-length optimisation method. PICL codes 1 = Uphill,
	 * 3 = numerical derivatives (not yet implemented in PICL).
	 */
	public enum BranchLengthMethod {
		NONE(0, "None", true),
		UPHILL(1, "Uphill", true),
		NUMERICAL_DERIVATIVES(3, "Numerical derivatives", false);

		private final int code;
		private final String displayName;
		private final boolean implemented;

		BranchLengthMethod(int code, String displayName, boolean implemented) {
			this.code = code;
			this.displayName = displayName;
			this.implemented = implemented;
		}

		public int code() {
			return code;
		}

		public String displayName() {
			return displayName;
		}

		public boolean isImplemented() {
			return implemented;
		}

		@Override
		public String toString() {
			return displayName;
		}

		public static BranchLengthMethod fromCode(int code) {
			for (var v : values()) if (v.code == code) return v;
			throw new IllegalArgumentException("Unknown BranchLengthMethod code: " + code);
		}
	}

	/**
	 * Tree-search method. PICL codes 1 = NNI, 2 = simulated-annealing NNI.
	 */
	public enum TreeSearchMethod {
		NONE(0, "None", false),
		NNI(1, "NNI", false),
		SA_NNI(2, "Simulated annealing NNI", true);

		private final int code;
		private final String displayName;
		private final boolean usesCoolingRate;

		TreeSearchMethod(int code, String displayName, boolean usesCoolingRate) {
			this.code = code;
			this.displayName = displayName;
			this.usesCoolingRate = usesCoolingRate;
		}

		public int code() {
			return code;
		}

		public String displayName() {
			return displayName;
		}

		public boolean usesCoolingRate() {
			return usesCoolingRate;
		}

		@Override
		public String toString() {
			return displayName;
		}

		public static TreeSearchMethod fromCode(int code) {
			for (var v : values()) if (v.code == code) return v;
			throw new IllegalArgumentException("Unknown TreeSearchMethod code: " + code);
		}
	}

	/**
	 * Bootstrap procedure (PICL {@code Boot_type}). Introduced in PICL 1.0.5,
	 * replacing the older single {@code Bootstrap: <int>} option.
	 * <ul>
	 *   <li>0 = no bootstrapping.</li>
	 *   <li>1 = tree bootstrap: a tree is re-estimated from each bootstrap
	 *       sample (simulated annealing), giving node-support values.</li>
	 *   <li>2 = branch-length bootstrap on a fixed tree: speciation times are
	 *       re-estimated per replicate, giving confidence intervals. Requires
	 *       Opt_bl &ne; 0. This matches the behaviour of the old option.</li>
	 * </ul>
	 * Either option writes its replicate results to {@code boots.dat}.
	 */
	public enum BootstrapType {
		NONE(0, "None"),
		TREE(1, "Tree bootstrap (node support)"),
		BRANCH_LENGTH(2, "Branch-length bootstrap (fixed tree)");

		private final int code;
		private final String displayName;

		BootstrapType(int code, String displayName) {
			this.code = code;
			this.displayName = displayName;
		}

		public int code() {
			return code;
		}

		public String displayName() {
			return displayName;
		}

		@Override
		public String toString() {
			return displayName;
		}

		public static BootstrapType fromCode(int code) {
			for (var v : values()) if (v.code == code) return v;
			throw new IllegalArgumentException("Unknown BootstrapType code: " + code);
		}
	}

	/**
	 * Backs the two RadioButtons in the startingTreeToggleGroup.
	 */
	public enum StartingTreeSource {READ_FROM_FILE, GENERATE_RANDOM}

	// =================================================================
	//  Row type for the species/lineages TableView
	//  (species are user-defined per alignment, so not an enum)
	// =================================================================

	public static class LineageAssignment {
		private final int index;
		private String lineage;
		private String species;

		public LineageAssignment(int index, String lineage, String species) {
			this.index = index;
			this.lineage = lineage;
			this.species = species;
		}

		public int getIndex() {
			return index;
		}

		public String getLineage() {
			return lineage;
		}

		/**
		 * Replaces the lineage name. Used by the FASTA-input path to
		 * temporarily swap in placeholder names while writing the
		 * settings file PICL reads, then restore originals.
		 */
		public void setLineage(String lineage) {
			this.lineage = lineage;
		}

		public String getSpecies() {
			return species;
		}

		public void setSpecies(String species) {
			this.species = species;
		}
	}

	// =================================================================
	//  Scalar parameter fields (defaults match the mockup)
	// =================================================================

	private Model model = Model.CIS_GAMMA;
	private String alignmentFile = "";
	private boolean includeAllSites = true;
	private double theta = 0.004;    // 4Nₑμ (PICL >= 1.2; earlier PICL effectively read 2Nₑμ)
	private double alpha = 10.0;     // population-size param; required for Model 5 (MSC-JC69, variable Nₑ)
	private double lambda = 500.0;   // population-size param; required for Model 5 (MSC-JC69, variable Nₑ)
	private double gammaRate = 1.0;
	private int gammaCategories = 4;

	private StartingTreeSource startingTreeSource = StartingTreeSource.GENERATE_RANDOM;
	private String treeFile = "";
	private boolean useBranchLengthsFromTree = true;

	private BranchLengthMethod branchLengthMethod = BranchLengthMethod.UPHILL;
	private long branchLengthIterations = 1_000_000L;

	private TreeSearchMethod treeSearchMethod = TreeSearchMethod.SA_NNI;
	private long treeSearchIterations = 30_000L;
	private int multiIter = 3;
	private double probBound = 0.05;
	private int testIncr = 250;
	private double optSlope = -0.01;
	private double coolingRate = 0.005;

	private BootstrapType bootstrapType = BootstrapType.NONE;
	private int bootstrapReplicates = 0;   // Nboot
	private boolean verboseOutput = true;
	private long randomSeed1 = 12345L;
	private long randomSeed2 = 67890L;

	/**
	 * Ordered list of species names — written as the second post-header line.
	 */
	private final ObservableList<String> species = FXCollections.observableArrayList();

	private final ObservableList<LineageAssignment> lineageAssignments =
			FXCollections.observableArrayList();

	// =================================================================
	//  Getters / setters
	// =================================================================

	public Model getModel() {
		return model;
	}

	public void setModel(Model v) {
		this.model = v;
	}

	public String getAlignmentFile() {
		return alignmentFile;
	}

	public void setAlignmentFile(String v) {
		this.alignmentFile = v;
	}

	public boolean isIncludeAllSites() {
		return includeAllSites;
	}

	public void setIncludeAllSites(boolean v) {
		this.includeAllSites = v;
	}

	public double getTheta() {
		return theta;
	}

	public void setTheta(double v) {
		this.theta = v;
	}

	public double getAlpha() {
		return alpha;
	}

	public void setAlpha(double v) {
		this.alpha = v;
	}

	public double getLambda() {
		return lambda;
	}

	public void setLambda(double v) {
		this.lambda = v;
	}

	public double getGammaRate() {
		return gammaRate;
	}

	public void setGammaRate(double v) {
		this.gammaRate = v;
	}

	public int getGammaCategories() {
		return gammaCategories;
	}

	public void setGammaCategories(int v) {
		this.gammaCategories = v;
	}

	public StartingTreeSource getStartingTreeSource() {
		return startingTreeSource;
	}

	public void setStartingTreeSource(StartingTreeSource v) {
		this.startingTreeSource = v;
	}

	public String getTreeFile() {
		return treeFile;
	}

	public void setTreeFile(String v) {
		this.treeFile = v;
	}

	public boolean isUseBranchLengthsFromTree() {
		return useBranchLengthsFromTree;
	}

	public void setUseBranchLengthsFromTree(boolean v) {
		this.useBranchLengthsFromTree = v;
	}

	public BranchLengthMethod getBranchLengthMethod() {
		return branchLengthMethod;
	}

	public void setBranchLengthMethod(BranchLengthMethod v) {
		this.branchLengthMethod = v;
	}

	public long getBranchLengthIterations() {
		return branchLengthIterations;
	}

	public void setBranchLengthIterations(long v) {
		this.branchLengthIterations = v;
	}

	public TreeSearchMethod getTreeSearchMethod() {
		return treeSearchMethod;
	}

	public void setTreeSearchMethod(TreeSearchMethod v) {
		this.treeSearchMethod = v;
	}

	public long getTreeSearchIterations() {
		return treeSearchIterations;
	}

	public void setTreeSearchIterations(long v) {
		this.treeSearchIterations = v;
	}

	public int getMultiIter() {
		return multiIter;
	}

	public void setMultiIter(int v) {
		this.multiIter = v;
	}

	public double getProbBound() {
		return probBound;
	}

	public void setProbBound(double v) {
		this.probBound = v;
	}

	public int getTestIncr() {
		return testIncr;
	}

	public void setTestIncr(int v) {
		this.testIncr = v;
	}

	public double getOptSlope() {
		return optSlope;
	}

	public void setOptSlope(double v) {
		this.optSlope = v;
	}

	public double getCoolingRate() {
		return coolingRate;
	}

	public void setCoolingRate(double v) {
		this.coolingRate = v;
	}

	public BootstrapType getBootstrapType() {
		return bootstrapType;
	}

	public void setBootstrapType(BootstrapType v) {
		this.bootstrapType = v;
	}

	public int getBootstrapReplicates() {
		return bootstrapReplicates;
	}

	public void setBootstrapReplicates(int v) {
		this.bootstrapReplicates = v;
	}

	public boolean isVerboseOutput() {
		return verboseOutput;
	}

	public void setVerboseOutput(boolean v) {
		this.verboseOutput = v;
	}

	public long getRandomSeed1() {
		return randomSeed1;
	}

	public void setRandomSeed1(long v) {
		this.randomSeed1 = v;
	}

	public long getRandomSeed2() {
		return randomSeed2;
	}

	public void setRandomSeed2(long v) {
		this.randomSeed2 = v;
	}

	public ObservableList<String> getSpecies() {
		return species;
	}

	public ObservableList<LineageAssignment> getLineageAssignments() {
		return lineageAssignments;
	}

	// =================================================================
	//  PICL settings file I/O
	//
	//  Format (line-based; since PICL 1.2 every keyword is checked, so names
	//  and order must match exactly):
	//
	//      Model: <int>
	//      Gaps: <0|1>
	//      Boot_type: <0|1|2>          0 = none, 1 = tree, 2 = branch-length (fixed tree)
	//      Nboot: <int>                number of bootstrap replicates
	//      Theta: <double>             4Nₑμ
	//      Alpha: <double>             population-size param (Model 5; MSC-JC69)
	//      Lambda: <double>            population-size param (Model 5; MSC-JC69)
	//      Rate_param: <double>
	//      Random_tree: <0|1>          1 = generate, 0 = read from file
	//      Opt_bl: <int>               branch-length method code
	//      User_bl: <0|1>              use branch lengths from user tree
	//      Num_opt: <long>             branch-length iterations
	//      Seed1: <long>
	//      Seed2: <long>
	//      Num_cat: <int>
	//      Tree_search: <int>          tree-search method code
	//      Max_iter: <long>            tree-search iterations
	//      Multi_iter: <int>           multi-start iterations
	//      Prob_bound: <double>        acceptance-probability bound
	//      Test_incr: <int>            test increment
	//      Opt_slope: <double>         optimisation slope threshold
	//      Beta: <double>
	//      Verbose: <0|1>
	//      <speciesCount>
	//      <space-separated species names>
	//      <species> <lineage>         repeated, one line per lineage
	// =================================================================

	/**
	 * PICL settings-file key names (header section).
	 */
	public static final class Key {
		public static final String MODEL = "Model";
		public static final String GAPS = "Gaps";          // 1 = include all sites
		public static final String BOOT_TYPE = "Boot_type";    // 0 = none, 1 = tree, 2 = branch-length (fixed tree)
		public static final String NBOOT = "Nboot";        // number of bootstrap replicates
		/**
		 * Legacy key from PICL &lt; 1.0.5, when a single {@code Bootstrap: <int>}
		 * combined type and replicate count. Recognised on read only so old
		 * settings files still load; never written.
		 */
		public static final String BOOTSTRAP_LEGACY = "Bootstrap";
		public static final String THETA = "Theta";         // 4Nₑμ since PICL 1.2
		public static final String ALPHA = "Alpha";         // population-size param (Model 5)
		public static final String LAMBDA = "Lambda";        // population-size param (Model 5)
		public static final String RATE_PARAM = "Rate_param";    // gamma rate
		public static final String RANDOM_TREE = "Random_tree";   // 1 = generate, 0 = read
		public static final String OPT_BL = "Opt_bl";        // branch-length method code
		public static final String USER_BL = "User_bl";       // use branch lengths from tree
		public static final String NUM_OPT = "Num_opt";       // branch-length iterations
		public static final String SEED1 = "Seed1";
		public static final String SEED2 = "Seed2";
		public static final String NUM_CAT = "Num_cat";       // gamma categories
		public static final String TREE_SEARCH = "Tree_search";   // tree-search method code
		public static final String MAX_ITER = "Max_iter";      // tree-search iterations
		/**
		 * Legacy name of {@link #MAX_ITER} in PICL &lt; 1.2. Recognised on read
		 * only so old settings files keep their iteration count; never written.
		 */
		public static final String NUM_ITER_LEGACY = "Num_iter";
		public static final String MULTI_ITER = "Multi_iter";   // multi-start iterations
		public static final String PROB_BOUND = "Prob_bound";   // acceptance probability bound
		public static final String TEST_INCR = "Test_incr";    // test increment
		public static final String OPT_SLOPE = "Opt_slope";    // optimisation slope threshold
		public static final String BETA = "Beta";          // cooling rate
		public static final String VERBOSE = "Verbose";

		private Key() {
		}
	}

	/**
	 * All header keys this version understands, in canonical order. Used to
	 * detect settings files saved by an older PICL version (one or more keys
	 * absent) so the user can be told the file is outdated rather than having
	 * the missing values silently filled with defaults.
	 */
	private static final List<String> KNOWN_KEYS = List.of(
			Key.MODEL, Key.GAPS, Key.BOOT_TYPE, Key.NBOOT, Key.THETA, Key.ALPHA, Key.LAMBDA, Key.RATE_PARAM,
			Key.RANDOM_TREE, Key.OPT_BL, Key.USER_BL, Key.NUM_OPT, Key.SEED1, Key.SEED2,
			Key.NUM_CAT, Key.TREE_SEARCH, Key.MAX_ITER, Key.MULTI_ITER, Key.PROB_BOUND,
			Key.TEST_INCR, Key.OPT_SLOPE, Key.BETA, Key.VERBOSE);

	/**
	 * Outcome of {@link #load(Path)}: the parsed settings plus any human-readable
	 * warnings. {@code usable} is false only when the file had no recognisable
	 * PICL content at all.
	 */
	public static final class LoadResult {
		private final Settings settings;
		private final List<String> warnings;
		private final boolean usable;

		LoadResult(Settings settings, List<String> warnings, boolean usable) {
			this.settings = settings;
			this.warnings = warnings;
			this.usable = usable;
		}

		public Settings settings() {
			return settings;
		}

		public List<String> warnings() {
			return warnings;
		}

		public boolean isUsable() {
			return usable;
		}

		public boolean hasWarnings() {
			return !warnings.isEmpty();
		}
	}

	/**
	 * Backward-compatible reader: returns just the settings and discards any
	 * warnings. Prefer {@link #load(Path)} in UI code so version/format
	 * problems can be reported to the user.
	 */
	public static Settings read(Path path) throws IOException {
		return load(path).settings();
	}

	/**
	 * Best-effort, version-tolerant reader.
	 * <p>
	 * A settings file is a convenience and every field has a sane default, so we
	 * never discard the whole file because one line is stale or malformed.
	 * Instead we apply everything we understand and collect human-readable
	 * {@code warnings} for anything we cannot:
	 * <ul>
	 *   <li><b>Missing known keys</b> &rarr; file predates this version; defaults
	 *       applied (e.g. an old file with no {@code Lambda}).</li>
	 *   <li><b>Unrecognised keys</b> &rarr; possibly from a newer version; ignored.</li>
	 *   <li><b>Unparseable values / unknown codes</b> &rarr; default kept.</li>
	 *   <li><b>Structural problems</b> (species count, lineage lines) &rarr; skipped.</li>
	 * </ul>
	 * Only a genuine I/O failure throws. Callers should display
	 * {@link LoadResult#warnings()} whenever {@link LoadResult#hasWarnings()}.
	 */
	public static LoadResult load(Path path) throws IOException {
		var settings = new Settings();
		var warnings = new ArrayList<String>();
		var seenKeys = new LinkedHashSet<String>();
		var lines = Files.readAllLines(path);   // genuine I/O errors propagate to the caller
		int i = 0;
		int applied = 0;

		// ----- header section: "Key: value" lines -----
		while (i < lines.size()) {
			var line = lines.get(i).trim();
			if (line.isEmpty()) {
				i++;
				continue;
			}
			int colon = line.indexOf(':');
			if (colon < 0) break;                       // first non-key line: species count
			var key = line.substring(0, colon).trim();
			var val = line.substring(colon + 1).trim();
			seenKeys.add(key);
			try {
				if (applyHeaderEntry(settings, key, val)) {
					applied++;
				} else {
					warnings.add("Unrecognised setting “" + key
								 + "” was ignored (it may come from a newer PICL version).");
				}
			} catch (RuntimeException badValue) {
				warnings.add("Setting “" + key + ": " + val + "” could not be read ("
							 + shortReason(badValue) + "); the default was kept.");
			}
			i++;
		}

		// ----- legacy "Bootstrap" key (PICL < 1.0.5) -----
		if (seenKeys.contains(Key.BOOTSTRAP_LEGACY)) {
			// It was mapped onto Boot_type/Nboot above; treat those as present so
			// they aren't reported as "missing", and explain the reinterpretation.
			seenKeys.add(Key.BOOT_TYPE);
			seenKeys.add(Key.NBOOT);
			warnings.add("This file uses the old “Bootstrap” setting (PICL < 1.0.5). It was read as "
						 + settings.bootstrapReplicates + " replicate(s) of a "
						 + BootstrapType.BRANCH_LENGTH.displayName().toLowerCase()
						 + "; please review the Boot_type and Nboot values before running.");
		}

		// ----- legacy "Num_iter" key (PICL < 1.2), renamed "Max_iter" -----
		if (seenKeys.contains(Key.NUM_ITER_LEGACY))
			seenKeys.add(Key.MAX_ITER);   // value was applied above; don't report it as missing

		// ----- Theta changed meaning in PICL 1.2 (2Nₑμ -> 4Nₑμ); warn only -----
		// Alpha and Max_iter first appeared in 1.2, so a file using Num_iter or
		// lacking Alpha was written for an earlier version. Theta is ignored by Model 5.
		boolean pre12 = seenKeys.contains(Key.NUM_ITER_LEGACY) || !seenKeys.contains(Key.ALPHA);
		if (applied > 0 && pre12 && seenKeys.contains(Key.THETA) && settings.model != Model.CIS_VARPOP)
			warnings.add("This file appears to have been written for a PICL version before 1.2. PICL now "
						 + "reads Theta as 4Nₑμ, whereas earlier versions effectively used the value as 2Nₑμ. "
						 + "To reproduce earlier results, double Theta (here from " + settings.theta + " to "
						 + 2 * settings.theta + "). Theta was left unchanged.");

		// ----- older-version detection: known keys that never appeared -----
		if (applied > 0) {
			var missing = new ArrayList<String>();
			for (var k : KNOWN_KEYS) if (!seenKeys.contains(k)) missing.add(k);
			if (!missing.isEmpty())
				warnings.add("This file does not contain: " + String.join(", ", missing)
							 + ". It looks like it was saved by an older PICL version, so defaults "
							 + "were used for the missing value(s).");
		}

		// ----- species count -----
		while (i < lines.size() && lines.get(i).trim().isEmpty()) i++;
		if (i >= lines.size()) {
			warnings.add("No species section was found; only the header settings were loaded.");
			return new LoadResult(settings, warnings, applied > 0);
		}
		int speciesCount;
		try {
			speciesCount = Integer.parseInt(lines.get(i).trim());
			i++;
		} catch (NumberFormatException nfe) {
			warnings.add("Expected a species count but found “" + lines.get(i).trim()
						 + "”; species and lineages were skipped.");
			return new LoadResult(settings, warnings, applied > 0);
		}

		// ----- species names (space-separated, on one line) -----
		while (i < lines.size() && lines.get(i).trim().isEmpty()) i++;
		if (i >= lines.size()) {
			warnings.add("The species list is missing after its count; only the header was loaded.");
			return new LoadResult(settings, warnings, applied > 0);
		}
		var names = lines.get(i).trim().split("\\s+");
		if (names.length != speciesCount)
			warnings.add("The species count (" + speciesCount + ") does not match the "
						 + names.length + " name(s) listed; the listed names were used.");
		settings.species.setAll(Arrays.asList(names));
		i++;

		// ----- lineage assignments: "<species> <lineage>" -----
		int idx = 1;
		while (i < lines.size()) {
			var line = lines.get(i).trim();
			i++;
			if (line.isEmpty()) continue;
			var parts = line.split("\\s+", 2);
			if (parts.length < 2) {
				warnings.add("Ignored a malformed lineage line: “" + line + "”.");
				continue;
			}
			settings.lineageAssignments.add(new LineageAssignment(idx++, parts[1], parts[0]));
		}
		return new LoadResult(settings, warnings, applied > 0);
	}

	private static String shortReason(RuntimeException e) {
		if (e instanceof NumberFormatException) return "not a number";
		var m = e.getMessage();
		return (m == null || m.isBlank()) ? e.getClass().getSimpleName() : m;
	}

	/**
	 * Applies one header entry; returns true if the key was recognised.
	 */
	private static boolean applyHeaderEntry(Settings s, String key, String value) {
		switch (key) {
			case Key.MODEL -> s.model = Model.fromCode(Integer.parseInt(value));
			case Key.GAPS -> s.includeAllSites = parseBool01(value);
			case Key.BOOT_TYPE -> s.bootstrapType = BootstrapType.fromCode(Integer.parseInt(value));
			case Key.NBOOT -> s.bootstrapReplicates = Integer.parseInt(value);
			case Key.BOOTSTRAP_LEGACY -> {
				// Pre-1.0.5 files had a single "Bootstrap: <int>", which was a
				// branch-length bootstrap on a fixed tree. Map it onto the new pair.
				int n = Integer.parseInt(value);
				s.bootstrapReplicates = n;
				s.bootstrapType = (n > 0) ? BootstrapType.BRANCH_LENGTH : BootstrapType.NONE;
			}
			case Key.THETA -> s.theta = Double.parseDouble(value);
			case Key.ALPHA -> s.alpha = Double.parseDouble(value);
			case Key.LAMBDA -> s.lambda = Double.parseDouble(value);
			case Key.RATE_PARAM -> s.gammaRate = Double.parseDouble(value);
			case Key.RANDOM_TREE -> s.startingTreeSource = parseBool01(value)
					? StartingTreeSource.GENERATE_RANDOM
					: StartingTreeSource.READ_FROM_FILE;
			case Key.OPT_BL -> s.branchLengthMethod = BranchLengthMethod.fromCode(Integer.parseInt(value));
			case Key.USER_BL -> s.useBranchLengthsFromTree = parseBool01(value);
			case Key.NUM_OPT -> s.branchLengthIterations = Long.parseLong(value);
			case Key.SEED1 -> s.randomSeed1 = Long.parseLong(value);
			case Key.SEED2 -> s.randomSeed2 = Long.parseLong(value);
			case Key.NUM_CAT -> s.gammaCategories = Integer.parseInt(value);
			case Key.TREE_SEARCH -> s.treeSearchMethod = TreeSearchMethod.fromCode(Integer.parseInt(value));
			case Key.MAX_ITER, Key.NUM_ITER_LEGACY -> s.treeSearchIterations = Long.parseLong(value);
			case Key.MULTI_ITER -> s.multiIter = Integer.parseInt(value);
			case Key.PROB_BOUND -> s.probBound = enforceBounds(0.0, 1.0, Double.parseDouble(value));
			case Key.TEST_INCR -> s.testIncr = Integer.parseInt(value);
			case Key.OPT_SLOPE -> s.optSlope = Double.parseDouble(value);
			case Key.BETA -> s.coolingRate = Double.parseDouble(value);
			case Key.VERBOSE -> s.verboseOutput = parseBool01(value);
			default -> {
				return false;   // unknown key — caller records a warning
			}
		}
		return true;
	}

	public static double enforceBounds(double min, double max, double value) {
		return Math.max(min, Math.min(max, value));
	}

	/**
	 * Writes this instance to a PICL settings file in the canonical format.
	 */
	public void write(Path path) throws IOException {
		try (Writer w = Files.newBufferedWriter(path)) {
			writeTo(w);
		}
	}

	/**
	 * Writes the canonical PICL settings format to any Writer.
	 */
	public void writeTo(Writer w) throws IOException {
		// header — names and order must match PICL's main.c exactly (checked since PICL 1.2)
		kv(w, Key.MODEL, Integer.toString(model.code()));
		kv(w, Key.GAPS, bool01(includeAllSites));
		kv(w, Key.BOOT_TYPE, Integer.toString(bootstrapType.code()));
		kv(w, Key.NBOOT, Integer.toString(bootstrapReplicates));
		kv(w, Key.THETA, Double.toString(theta));
		kv(w, Key.ALPHA, Double.toString(alpha));
		kv(w, Key.LAMBDA, Double.toString(lambda));
		kv(w, Key.RATE_PARAM, Double.toString(gammaRate));
		kv(w, Key.RANDOM_TREE, bool01(startingTreeSource == StartingTreeSource.GENERATE_RANDOM));
		kv(w, Key.OPT_BL, Integer.toString(branchLengthMethod.code()));
		kv(w, Key.USER_BL, bool01(useBranchLengthsFromTree));
		kv(w, Key.NUM_OPT, Long.toString(branchLengthIterations));
		kv(w, Key.SEED1, Long.toString(randomSeed1));
		kv(w, Key.SEED2, Long.toString(randomSeed2));
		kv(w, Key.NUM_CAT, Integer.toString(gammaCategories));
		kv(w, Key.TREE_SEARCH, Integer.toString(treeSearchMethod.code()));
		kv(w, Key.MAX_ITER, Long.toString(treeSearchIterations));
		kv(w, Key.MULTI_ITER, Integer.toString(multiIter));
		kv(w, Key.PROB_BOUND, Double.toString(probBound));
		kv(w, Key.TEST_INCR, Integer.toString(testIncr));
		kv(w, Key.OPT_SLOPE, Double.toString(optSlope));
		kv(w, Key.BETA, Double.toString(coolingRate));
		kv(w, Key.VERBOSE, bool01(verboseOutput));

		// species block — ensure species list is consistent with the assignments
		var speciesToWrite = effectiveSpecies();
		w.write(Integer.toString(speciesToWrite.size()));
		w.write('\n');
		w.write(String.join(" ", speciesToWrite));
		w.write('\n');

		// lineage assignments: "<species> <lineage>"
		for (var la : lineageAssignments) {
			w.write(la.getSpecies() == null ? "" : la.getSpecies());
			w.write(' ');
			w.write(la.getLineage() == null ? "" : la.getLineage());
			w.write('\n');
		}
	}

	/**
	 * Returns the species list, or — if empty — the unique species from the lineage rows.
	 */
	private List<String> effectiveSpecies() {
		if (!species.isEmpty()) return new ArrayList<>(species);
		var ordered = new LinkedHashSet<String>();
		for (var la : lineageAssignments) {
			var sp = la.getSpecies();
			if (sp != null && !sp.isBlank()) ordered.add(sp);
		}
		return new ArrayList<>(ordered);
	}

	/**
	 * Renders the same content write() would produce — used by the Preview button.
	 */
	public String preview() {
		var sw = new StringWriter();
		try {
			writeTo(sw);
		} catch (IOException ex) {
			return "Error: " + ex.getMessage();
		}
		return sw.toString();
	}

	private static void kv(Writer w, String key, String value) throws IOException {
		w.write(key);
		w.write(": ");
		w.write(value);
		w.write('\n');
	}

	private static String bool01(boolean v) {
		return v ? "1" : "0";
	}

	private static boolean parseBool01(String v) {
		return "1".equals(v.trim());
	}

	/**
	 * Validate; returns a list of human-readable problems (empty = OK).
	 */
	public List<String> validate() {
		var problems = new java.util.ArrayList<String>();
		if (alignmentFile == null || alignmentFile.isBlank())
			problems.add("Alignment file is empty.");
		if (model != Model.CIS_VARPOP && theta <= 0) problems.add("θ must be > 0.");
		if (model == Model.CIS_VARPOP && !(alpha > 0))
			problems.add("α must be > 0 for the variable-population-size model (Model 5).");
		if (model == Model.CIS_VARPOP && !(lambda > 0))
			problems.add("λ must be > 0 for the variable-population-size model (Model 5).");
		if (gammaCategories < 1) problems.add("Gamma categories must be ≥ 1.");
		if (branchLengthIterations < 1) problems.add("Branch-length iterations must be ≥ 1.");
		if (treeSearchIterations < 1) problems.add("Tree-search iterations must be ≥ 1.");
		if (treeSearchMethod.usesCoolingRate() && coolingRate <= 0)
			problems.add("Cooling rate β must be > 0 when using simulated annealing.");
		if (bootstrapReplicates < 0) problems.add("Number of bootstrap replicates (Nboot) cannot be negative.");
		if (bootstrapType != BootstrapType.NONE && bootstrapReplicates < 1)
			problems.add("Select at least one bootstrap replicate (Nboot) for “"
						 + bootstrapType.displayName() + "”, or set the bootstrap type to None.");
		if (bootstrapType == BootstrapType.TREE && bootstrapReplicates > 0
			&& treeSearchMethod != TreeSearchMethod.SA_NNI)
			problems.add("Tree bootstrap re-estimates a tree per replicate, so the tree search must be “"
						 + TreeSearchMethod.SA_NNI.displayName() + "” (Tree_search = 2).");
		if (bootstrapType == BootstrapType.BRANCH_LENGTH && bootstrapReplicates > 0) {
			if (branchLengthMethod == BranchLengthMethod.NONE)
				problems.add("Branch-length bootstrap requires a branch-length optimisation method (Opt_bl ≠ 0).");
			if (treeSearchMethod != TreeSearchMethod.NONE)
				problems.add("Branch-length bootstrap runs on a fixed tree, so the tree search must be “"
							 + TreeSearchMethod.NONE.displayName() + "” (Tree_search = 0).");
			if (startingTreeSource != StartingTreeSource.READ_FROM_FILE)
				problems.add("Branch-length bootstrap needs the tree of interest: set the starting tree to "
							 + "“Read from file” and provide the tree.");
		}
		if (startingTreeSource == StartingTreeSource.READ_FROM_FILE
			&& (treeFile == null || treeFile.isBlank()))
			problems.add("Tree file is empty but starting tree is set to read from file.");
		if (!branchLengthMethod.isImplemented())
			problems.add(branchLengthMethod.displayName() + " is not yet implemented in PICL.");
		return problems;
	}
}