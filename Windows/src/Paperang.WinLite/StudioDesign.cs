namespace Paperang.WinLite;

internal static class StudioDesign
{
	internal static Color Canvas => Role(0xF7F7F8, SystemColors.Control);
	internal static Color Surface => Role(0xFFFFFF, SystemColors.Window);
	internal static Color Container => Role(0xEDEDEF, SystemColors.Control);
	internal static Color Text => Role(0x242426, SystemColors.WindowText);
	internal static Color Muted => Role(0x606068, SystemColors.WindowText);
	internal static Color Selection => Role(0xE3EAF5, SystemColors.Highlight);
	internal static Color SelectionText => Role(0x304D78, SystemColors.HighlightText);

	private static Color Role(int rgb, Color highContrast) =>
		SystemInformation.HighContrast ? highContrast : Color.FromArgb(unchecked((int)0xff000000) | rgb);
}
