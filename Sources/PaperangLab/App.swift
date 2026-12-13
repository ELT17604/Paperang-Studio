import SwiftUI
import ProtocolCore
import PrintCore
@main enum PaperangEntry
{
	@MainActor static var offlineLab: Lab?
	@MainActor static func main()
	{
		if ProcessInfo.processInfo.arguments.contains("--api-offline")
		{
			FileHandle.standardError.write(Data("Paperang Studio offline API starting\n".utf8))
			offlineLab = Lab(offline: true)
			if offlineLab?.api == nil
			{
				FileHandle.standardError.write(Data(((offlineLab?.error ?? "API not enabled") + "\n").utf8))
				return
			}
			dispatchMain()
		} else
		{
			PaperangApp.main()
		}
	}
}
@MainActor struct PaperangApp: App
{
	@AppStorage("studio.language") var language = StudioLanguage.system
	@NSApplicationDelegateAdaptor(StudioLifecycle.self) private var lifecycle
	@StateObject var lab: Lab
	@AppStorage("studio.appearance") private var appearance = StudioAppearance.system
	init()
	{
		let model = Lab()
		_lab = StateObject(wrappedValue: model)
		StudioLifecycle.lab = model
	}
	var body: some Scene
	{
		Window("Paperang Studio", id: "main")
		{
			Content(lab: lab)
				.tint(StudioDesign.accent)
				.groupBoxStyle(StudioGroupStyle())
				.preferredColorScheme(appearance.scheme)
				.frame(minWidth: 1050, minHeight: 680)
		}.defaultSize(
			width: 1420, height: 940
		).commands
		{
			CommandGroup(replacing: .appInfo)
			{
				Button(language.label("About Paperang Studio"), action: lab.showAbout)
				Button(ui("检查 GitHub 更新…"), action: ReleaseUpdates.check)
			}
			CommandGroup(after: .newItem)
			{
				Divider()
				Button(ui("进入托盘模式"), action: lab.enterTray)
			}
			CommandMenu(ui("工作区"))
			{
				Button(ui("打印工作台")) { lab.page = "打印工作台" }
					.keyboardShortcut("1", modifiers: .command)
				Button(ui("打印机")) { lab.page = "打印机" }
					.keyboardShortcut("2", modifiers: .command)
				Button(ui("打印记录")) { lab.page = "打印记录" }
					.keyboardShortcut("3", modifiers: .command)
			}
		}
		Settings { StudioSettings() }
		MenuBarExtra(isInserted: Binding(get:
		{
			lab.trayMode
		}, set:
		{
			if !$0
		{
			lab.exitTray()
		} }))
		{
			TrayMenu(lab: lab)
		} label:
		{
			Image(
				systemName: lab.trayPrintPaused || lab.relayWarning ? "exclamationmark.triangle.fill" : "printer.fill"
			).help("Paperang Studio v" + AppIdentity.version)
		}.menuBarExtraStyle(.menu)
	}
}
struct Content: View
{
	@Environment(\.colorScheme) private var colorScheme
	@ObservedObject var lab: Lab
	@AppStorage("studio.language") var language = StudioLanguage.system
	private var columns = SwiftUI.State<NavigationSplitViewVisibility>(initialValue: .all)
	var body: some View
	{
		NavigationSplitView(columnVisibility: columns.projectedValue)
		{
			VStack(alignment: .leading, spacing: 16)
			{
				Label {
					Text("Paperang Studio").font(.title3.weight(.semibold))
				} icon: {
					Image(nsImage: NSApplication.shared.applicationIconImage)
						.resizable().scaledToFit().frame(width: 24, height: 24)
				}
				List(selection: $lab.page)
				{
					Label(language.label("Print workspace"), systemImage: "doc.richtext").tag("打印工作台")
					Label(language.label("Printer"), systemImage: "antenna.radiowaves.left.and.right").tag("打印机")
					Label(language.label("Print history"), systemImage: "clock").tag("打印记录")
					Label(language.label("Paper terminal"), systemImage: "terminal").tag("纸带终端")
					Label(language.label("Local API"), systemImage: "network").tag("本地 API")
					Label(language.label("Remote printing"), systemImage: "globe").tag("远程打印")
					if lab.engineer
					{
						Label(language.label("Engineering"), systemImage: "wrench.and.screwdriver").tag("工程界面")
					}
				}
				.listStyle(.inset)
				.foregroundStyle(colorScheme == .dark ? Color.white : Color.primary)
				.scrollContentBackground(.hidden)
				SettingsLink { Label(language.label("Preferences"), systemImage: "gearshape") }
				Toggle(ui("显示工程界面"), isOn: $lab.engineer).onChange(of: lab.engineer)
				{
					_, v in
					if !v && lab.page == "工程界面"
					{
						lab.page = "打印工作台"
					}
				}
				Divider()
				Toggle(ui("全局允许耗纸"), isOn: $lab.allowPaper).toggleStyle(.switch).onChange(of: lab.allowPaper)
				{
					_, v in
					if !v
					{
						lab.ttyAutoPrint = false
						lab.relayAutoPrint = false
						if lab.jobs.last?.status == "发送中"
						{
							lab.stopJob()
						}
					}
				}
				Text(lab.allowPaper ? ui("工作台 · 终端 · 远程 · API · 送纸已允许") : ui("开启后，本次运行全局生效")).font(.caption).foregroundStyle(
					.secondary)
				Divider()
				Label(
					lab.ready ? lab.connectedName : language.label("Disconnected"),
					systemImage: lab.ready ? "checkmark.circle.fill" : "circle.dotted"
				).foregroundStyle(lab.ready ? StudioDesign.success : Color(nsColor: .secondaryLabelColor))
				Text(language.label(lab.state)).font(.caption).textSelection(.enabled)
				Text(language.label(lab.batterySummary)).font(.caption)
				if lab.ready
				{
					Button(ui("刷新状态"), action: lab.refreshDevice).disabled(lab.busy)
					Button(ui("断开连接"), action: lab.disconnect)
				} else
				{
					Button(language.label("Connect printer"))
					{
						lab.page = "打印机"
					}
				}
				Divider()
				Button(ui("进入托盘模式"), action: lab.enterTray).help(ui("维持蓝牙和网络监听，自动允许网络请求打印"))
				Text("v" + AppIdentity.version).font(.caption2).foregroundStyle(.secondary)
				Text(AppIdentity.copyright).font(.caption).foregroundStyle(.secondary).textSelection(.enabled)
			}.padding(16).background(StudioDesign.surface)
				.navigationSplitViewColumnWidth(min: 208, ideal: 240, max: 280)
		} detail:
		{
			VStack(alignment: .leading, spacing: 16)
			{
				header
				if !lab.error.isEmpty
				{
					Label(language.label(lab.error), systemImage: "exclamationmark.triangle.fill").foregroundStyle(StudioDesign.error).textSelection(
						.enabled)
				}
				if !lab.notice.isEmpty
				{
					HStack
					{
						Text(language.label(lab.notice)).font(.callout).foregroundStyle(.secondary)
						Spacer()
						Button
						{
							lab.notice = ""
						} label:
						{
							Image(systemName: "xmark")
						}.buttonStyle(.plain).accessibilityLabel(ui("关闭提示"))
					}
				}
				switch lab.page
				{
				case "打印机": devices
				case "打印记录": history
				case "工程界面": engineering
				case "纸带终端": terminalPage
				case "本地 API": apiPage
				case "远程打印": relayPage
				default: workspace
				}
			}.padding(24)
				.frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
				.background(StudioDesign.canvas)
		}
	}
	var header: some View
	{
		HStack(alignment: .firstTextBaseline)
		{
			VStack(alignment: .leading, spacing: 4)
			{
				Text(language.label(pageTitle)).font(.system(.largeTitle, design: .serif).weight(.medium)).accessibilityAddTraits(.isHeader)
				Text(language.label(pageSubtitle)).font(.callout).foregroundStyle(.secondary)
			}
			Spacer()
			if lab.busy
			{
				ProgressView().controlSize(.small).accessibilityLabel(ui("正在处理打印机操作"))
			}
		}
	}
	private var pageTitle: String
	{
		switch lab.page
		{
		case "打印机": return "Printer"
		case "打印记录": return "Print history"
		case "纸带终端": return "Paper terminal"
		case "本地 API": return "Local API"
		case "远程打印": return "Remote printing"
		case "工程界面": return "Engineering"
		default: return "Print workspace"
		}
	}

	var pageSubtitle: String
	{
		switch lab.page
		{
		case "打印机": return "扫描附近设备，查看电量与纸仓状态"
		case "打印记录": return "当前会话的打印结果"
		case "纸带终端": return "将本地终端输出到真实纸带"
		case "本地 API": return "在本机集成打印、送纸与设备查询"
		case "远程打印": return "接收纸条，管理样式与访问权限"
		case "工程界面": return "设备字段、协议与原始传输记录"
		default: return "编辑内容，预览后打印"
		}
	}
	private func editPaper(addQR: Bool = false)
	{
		var draft = lab.paperComposition
		if addQR
		{
			guard draft.layers.count < 24 else
			{
				lab.notice = "排版已达 24 个对象，请先删除一个再插入二维码"
				return
			}
			let last = draft.layers.last?.frame.maxY ?? 8
			draft.layers.append(PaperLayer(.qr, y: min(last + 16, CGFloat(max(0, draft.height - 220)))))
			let index = draft.layers.count - 1
			draft.layers[index].frame.size.height = min(220, CGFloat(draft.height) - draft.layers[index].frame.minY)
		}
		lab.paperDraft = draft
	}
	var workspace: some View
	{
		VStack(spacing: 12)
		{
			HStack
			{
				Menu(ui("快捷预设"))
				{
					ForEach(["默认", "照片", "标签", "线稿"], id: \.self)
					{ name in Button(language.label(name))
					{
						lab.applyPreset(name)
					} }
				}
				Button(ui("导入预设"), action: lab.importPreset)
				Button(ui("保存预设"), action: lab.exportPreset)
				Spacer()
				Text(language.label(lab.mediaSummary)).font(.caption).foregroundStyle(.secondary)
			}.disabled(lab.busy)
			HSplitView
			{
				ScrollView
				{
					VStack(alignment: .leading, spacing: 18)
					{
						input
						if lab.mode != "高级排版" && lab.mode != "导入位图"
						{
							layout
						}
						if lab.mode != "导入位图"
						{
							imageProcessing
						}
						output
					}.padding(2)
				}.frame(minWidth: 330, idealWidth: 390, maxWidth: 470).disabled(lab.busy)
				VStack(alignment: .leading, spacing: 12)
				{
					HStack
					{
						Label(language.label("Print preview"), systemImage: "eye").font(.headline)
						Spacer()
						if lab.rendering
						{
							ProgressView().controlSize(.small)
						}
					}
					Text(language.label(lab.previewSummary).replacingOccurrences(of: "黑点", with: language.label("黑点"))).font(.caption.monospaced()).foregroundStyle(.secondary)
					if !lab.previewError.isEmpty
					{
						Text(language.label(lab.previewError)).foregroundStyle(StudioDesign.warning).textSelection(.enabled)
					}
					GeometryReader
					{ geometry in
						if let image = lab.preview
						{
							let width = max(1, min(460, geometry.size.width - 32))
							ScrollView
							{
								Image(nsImage: image).resizable().interpolation(.none).frame(
									width: width, height: width * image.size.height / 576
								).background(.white)
									.shadow(color: .black.opacity(0.15), radius: 5)
									.accessibilityLabel(language.label("Print preview"))
									.frame(maxWidth: .infinity)
									.padding(16)
							}
						} else
						{
							ContentUnavailableView(
								ui("尚无预览"), systemImage: "doc.viewfinder", description: Text(ui("输入文字或导入图片，调整参数后自动更新")))
						}
					}.background(StudioDesign.container, in: RoundedRectangle(cornerRadius: 12))
					HStack
					{
						Button(ui("导出PNG"))
						{
							lab.savePreview()
						}
						Button(ui("导出位图数据"))
						{
							lab.savePreview(raw: true)
						}
						Spacer()
						Text(ui("1黑0白 · 72字节/行")).font(.caption)
					}.disabled(lab.raster == nil || lab.busy)
				}.padding(16).frame(minWidth: 430)
					.background(StudioDesign.surface, in: RoundedRectangle(cornerRadius: 16))
			}
			Divider()
			footer
		}.sheet(isPresented: Binding(get:
		{
			lab.paperDraft != nil
		}, set:
		{
			if !$0
		{
			lab.paperDraft = nil
		} }))
		{
			if let paperDraft = lab.paperDraft
			{
				PaperEditor(draft: paperDraft)
				{
					composition in
					let raster = try composition.raster(settings: lab.settings)
					lab.paperComposition = composition
					lab.mode = "高级排版"
					lab.raster = raster
					lab.preview = raster.image
					lab.previewError = ""
				}
			}
		}
	}
	var input: some View
	{
		GroupBox
		{
			VStack(alignment: .leading, spacing: 12)
			{
				Picker(ui("内容"), selection: $lab.mode)
				{
					Text(ui("文字")).tag("文字")
					Text(ui("图片")).tag("图片")
					if !lab.paperComposition.layers.isEmpty
					{
						Text(ui("高级排版")).tag("高级排版")
					}
					if lab.importedRaster != nil
					{
						Text(ui("位图")).tag("导入位图")
					}
				}.pickerStyle(.segmented)
				HStack
				{
					Button(ui("高级排版…"))
					{
						editPaper()
					}
					Button(ui("插入二维码…"))
					{
						editPaper(addQR: true)
					}
				}
				Button(ui("导入位图…"), action: lab.importRaster)
				if lab.mode == "导入位图"
				{
					Text(lab.importedRasterName).lineLimit(2).textSelection(.enabled)
					Text(ui("直接使用原始黑白点阵。请核对右侧预览后打印。")).font(.caption).foregroundStyle(.secondary)
				}
				if lab.mode == "文字"
				{
					TextEditor(text: $lab.text).font(.system(size: 16)).frame(height: 130).overlay(
						RoundedRectangle(cornerRadius: 5).stroke(.quaternary))
					Text(ui("支持中文、换行和自动折行；最多10000字符，最终高度不超过1400像素。")).font(.caption).foregroundStyle(.secondary)
				} else if lab.mode == "图片"
				{
					Button(ui("选择图片…"), action: lab.importImage)
					Text(lab.sourceImage == nil ? language.label(lab.imageName) : lab.imageName).lineLimit(2).textSelection(.enabled)
					Text(ui("PNG / JPEG / HEIC / TIFF / BMP / GIF首帧，透明区域先合成白底，自动处理照片方向。")).font(.caption).foregroundStyle(
						.secondary)
				}
			}
		} label:
		{
			Label(ui("打印内容"), systemImage: "square.and.pencil")
		}
	}
	var layout: some View
	{
		GroupBox
		{
			VStack(alignment: .leading, spacing: 12)
			{
				if lab.mode == "文字"
				{
					SystemFontPicker(selection: $lab.settings.fontName)
					slider(ui("字号"), value: $lab.settings.fontSize, range: 8...96, step: 1)
					Toggle(ui("粗体"), isOn: $lab.settings.bold)
					slider(ui("行间距"), value: $lab.settings.lineSpacing, range: 0...40, step: 1)
				} else
				{
					Picker(ui("缩放方式"), selection: $lab.settings.imageFit)
					{
						ForEach(["适配宽度", "保持像素", "裁切填满"], id: \.self)
						{
							Text(language.label($0)).tag($0)
						}
					}
					Picker(ui("旋转"), selection: $lab.settings.rotation)
					{
						ForEach([0, 90, 180, 270], id: \.self)
						{
							Text("\($0)°").tag($0)
						}
					}
					if lab.settings.imageFit == "裁切填满"
					{
						integer(ui("裁切高度 px"), value: $lab.settings.cropHeight, range: 24...1400)
					}
				}
				Picker(ui("对齐"), selection: $lab.settings.alignment)
				{
					ForEach(["居左", "居中", "居右"], id: \.self)
					{
						Text(language.label($0)).tag($0)
					}
				}.pickerStyle(.segmented)
				integer(ui("左右最小边距 px"), value: $lab.settings.marginX, range: 0...120)
				integer(ui("上下边距 px"), value: $lab.settings.marginY, range: 0...200)
				integer(ui("内容宽度 px"), value: $lab.settings.contentWidth, range: 48...576)
				Text(ui("左右边距×2 + 内容宽度 ≤ 576。超出时暂停打印并显示原因，不会静默改变宽度。")).font(.caption).foregroundStyle(.secondary)
			}
		} label:
		{
			Label(ui("排版与尺寸"), systemImage: "ruler")
		}
	}
	var imageProcessing: some View
	{
		GroupBox
		{
			VStack(alignment: .leading, spacing: 12)
			{
				Picker(ui("黑白方式"), selection: $lab.settings.conversion)
				{
					ForEach(["阈值", "Floyd–Steinberg", "有序抖动"], id: \.self)
					{
						Text(language.label($0)).tag($0)
					}
				}
				slider(ui("黑白阈值"), value: $lab.settings.threshold, range: 0...255, step: 1)
				slider(ui("亮度"), value: $lab.settings.brightness, range: -100...100, step: 1)
				slider(ui("对比度"), value: $lab.settings.contrast, range: 0.2...3, step: 0.1)
				slider("Gamma", value: $lab.settings.gamma, range: 0.2...3, step: 0.1)
				Toggle(ui("黑白反相"), isOn: $lab.settings.invert)
				Text(ui("文字、线稿适合阈值；照片可尝试抖动。预览和实际发送共用同一份最终位图。")).font(.caption).foregroundStyle(.secondary)
			}
		} label:
		{
			Label(ui("黑白处理"), systemImage: "circle.lefthalf.filled")
		}
	}
	var output: some View
	{
		GroupBox
		{
			VStack(alignment: .leading, spacing: 12)
			{
				integer(ui("打印浓度"), value: $lab.settings.density, range: 0...100)
				integer(ui("份数"), value: $lab.settings.copies, range: 1...20)
				integer(ui("打印前送纸 行"), value: $lab.settings.feedBefore, range: 0...2000)
				integer(ui("打印后送纸 行"), value: $lab.settings.feedAfter, range: 0...2000)
				Toggle(ui("每份后都送纸"), isOn: $lab.settings.feedBetweenCopies)
				Text(ui("关闭时仅在整批末尾送纸。推荐浓度100、批后送纸160行。")).font(.caption).foregroundStyle(.secondary)
				Button(ui("仅应用浓度并回读"), action: lab.applyDensity).disabled(!lab.ready)
			}
		} label:
		{
			Label(ui("打印与送纸"), systemImage: "printer")
		}
	}
	var footer: some View
	{
		VStack(alignment: .leading, spacing: 10)
		{
			if lab.busy
			{
				ProgressView(value: lab.progress)
				Text(language.label(lab.jobStatus)).font(.caption)
			} else if !lab.jobs.isEmpty
			{
				Label(language.label(lab.jobStatus), systemImage: "checkmark.circle").font(.caption).foregroundStyle(.secondary)
			}
			HStack
			{
				Spacer()
				Button(language.label("仅送纸") + " · " + String(lab.settings.feedAfter), action: lab.feedPaper).disabled(
					!lab.ready || lab.busy || !lab.allowPaper)
				if lab.busy
				{
					Button(ui("停止并断开"), role: .destructive, action: lab.stopJob)
				}
				Button(language.label("打印") + " × " + String(lab.settings.copies), action: lab.submitJob).buttonStyle(StudioPrimaryButton()).disabled(
					!lab.canPrint)
			}
			Text(lab.busy ? ui("停止会阻止后续发送，无法撤回已进入打印机的内容。") : ui("576点固定画布 · 300 DPI · 发送后请核对实际纸面")).font(.caption)
				.foregroundStyle(.secondary)
		}
	}
	var devices: some View
	{
		VStack(alignment: .leading, spacing: 14)
		{
			HStack
			{
				Button(lab.scanning ? ui("扫描中…") : ui("扫描附近设备"), action: lab.scan).disabled(lab.scanning || lab.busy)
				Button(ui("重新初始化扫描"), action: lab.restartScanner).disabled(lab.ready || lab.busy || lab.peripheral != nil)
				Button(ui("刷新电量与纸仓"), action: lab.refreshDevice).disabled(!lab.ready || lab.busy)
				Toggle(ui("展示全部蓝牙设备"), isOn: $lab.showAllDevices)
			}
			Text(language.label(lab.scanSummary)).font(.caption).foregroundStyle(.secondary).textSelection(.enabled)
			List(lab.visibleDevices)
			{
				d in
				HStack
				{
					Image(systemName: d.name.contains("Paperang") ? "printer" : "wave.3.right").font(.title2)
					VStack(alignment: .leading)
					{
						Text(d.name).font(.headline)
						Text(d.rssi == 0 || d.rssi == 127 ? d.source : d.source + " · 信号 \(d.rssi) dBm")
							.foregroundStyle(.secondary)
						Text(d.id.uuidString).font(.caption.monospaced()).textSelection(.enabled)
					}
					Spacer()
					Button(ui("连接"))
					{
						lab.connect(d.id)
					}.disabled(lab.busy)
				}
			}
			GroupBox(ui("当前设备"))
			{
				VStack(alignment: .leading, spacing: 8)
				{
					Text(language.label(lab.connectedName)).font(.headline)
					Text(language.label(lab.mediaSummary))
					Text(language.label(lab.batterySummary))
					Text(ui("充电：暂无独立实时字段 · LED控制：当前协议未确认")).foregroundStyle(.secondary)
					Text(ui("更多原始字段与GATT信息可在左侧开启工程界面查看。")).font(.caption)
				}.frame(maxWidth: .infinity, alignment: .leading).padding(8)
			}
		}
	}
	var history: some View
	{
		VStack(alignment: .leading)
		{
			Text(ui("仅保存当前会话最近30项，不会自动重打失败任务。")).foregroundStyle(.secondary)
			if lab.jobs.isEmpty
			{
				ContentUnavailableView(ui("还没有打印记录"), systemImage: "clock", description: Text(ui("在工作台完成预览后发送一批打印")))
					.frame(maxWidth: .infinity, maxHeight: .infinity)
			} else
			{
				List(lab.jobs.reversed())
				{
					j in
					VStack(alignment: .leading, spacing: 6)
					{
						HStack
						{
							Text(language.label(j.title)).bold()
							Spacer()
							Text(j.date, style: .time)
						}
						Text(j.detail)
						Text(language.label(j.status)).foregroundStyle(.secondary)
					}
				}
			}
		}
	}
	var engineering: some View
	{
		VStack(alignment: .leading, spacing: 12)
		{
			Picker(ui("工程页面"), selection: $lab.engineerPage)
			{
				ForEach(["设备字段", "协议目录", "原始指令", "传输参数", "会话日志"], id: \.self)
				{
					Text(language.label($0)).tag($0)
				}
			}.pickerStyle(.segmented)
			switch lab.engineerPage
			{
			case "设备字段": fields
			case "协议目录": catalog
			case "原始指令": raw
			case "传输参数": transport
			default: logView
			}
		}
	}
	var fields: some View
	{
		VStack
		{
			HStack
			{
				Button(ui("读取全部已知GET"), action: lab.queryAll).disabled(!lab.ready || lab.busy)
				Button(ui("导出会话JSON"), action: lab.export)
				Spacer()
			}
			Table(lab.readings)
			{
				TableColumn(ui("字段"))
				{
					Text($0.title)
				}
				TableColumn(ui("值"))
				{
					Text($0.value).textSelection(.enabled)
				}
				TableColumn(ui("原始载荷"))
				{
					Text($0.raw).font(.caption.monospaced()).textSelection(.enabled)
				}
				TableColumn(ui("采样时间"))
				{
					Text($0.time, style: .time)
				}
			}
			DisclosureGroup(ui("GATT服务与原始读取"))
			{
				ScrollView
				{
					Text(lab.services.joined(separator: "\n")).font(.caption.monospaced()).textSelection(.enabled)
						.frame(maxWidth: .infinity, alignment: .leading)
				}.frame(height: 170)
			}
			Text(ui("ACK不是测量值。开盖位0010、合盖时缺纸位0001已在本机对照确认；其他位不猜测。ISSC/BT5050为蓝牙模块信息。")).font(.caption).foregroundStyle(
				.secondary)
		}
	}
	var catalog: some View
	{
		VStack
		{
			TextField(ui("搜索命令、说明、验证等级"), text: $lab.search).textFieldStyle(.roundedBorder)
			List(
				Command.all.filter
				{
					lab.search.isEmpty
						|| (commandLabel($0) + ui($0.kind) + ui($0.evidence) + ui($0.detail)).localizedCaseInsensitiveContains(lab.search)
				}
			)
			{
				c in
				VStack(alignment: .leading, spacing: 6)
				{
					HStack
					{
						Text(commandLabel(c)).font(.headline.monospaced())
						Spacer()
						Text(ui(c.kind))
						Text(ui(c.evidence)).foregroundStyle(.secondary)
					}
					Text(ui(c.detail)).textSelection(.enabled)
					if c.kind == "查询"
					{
						Button(ui("查询"))
						{
							lab.selected = c.code
							lab.querySelected()
						}.disabled(!lab.ready || lab.busy)
					}
				}.padding(.vertical, 5)
			}
			Text(ui("02 cmd index lengthLE payload CRC32LE 03 · CRC会话seed=0 · FF03是额度流控")).font(.caption.monospaced())
		}
	}
	private func commandLabel(_ command: Command) -> String
	{
		String(format: "0x%02X  ", command.code) + language.label(command.title)
	}
	var raw: some View
	{
		VStack(alignment: .leading, spacing: 14)
		{
			Text(ui("协议指令工作台")).font(.title2)
			Picker(ui("只读目录"), selection: $lab.selected)
			{
				ForEach(Command.all.filter
				{
					$0.kind == "查询"
				})
				{
					Text(commandLabel($0)).tag($0.code)
				}
			}
			Button(ui("发送GET查询"), action: lab.querySelected).disabled(!lab.ready || lab.busy)
			HStack
			{
				TextField(ui("命令，例如04"), text: $lab.rawCommand).frame(width: 160)
				TextField(ui("载荷，例如01"), text: $lab.rawPayload)
			}.textFieldStyle(.roundedBorder)
			Toggle(ui("解锁工程参数写入（每次发送前仍确认）"), isOn: $lab.allowEngineeringWrites)
			Text(
				ui("GET固定载荷01。已开放19浓度、1A送纸、1E关机时间、27间隙、2C纸张类型、14工厂模式、1B/22测试页的格式校验。工厂模式/间隙语义未验证，可能改变持久参数。固件更新、压缩位图及未知指令不开放。")
			).font(.caption).foregroundStyle(.secondary)
			Button(ui("构造帧并发送一次"), action: lab.engineeringSend).disabled(!lab.ready || lab.busy)
			logView
		}.disabled(lab.busy)
	}
	var transport: some View
	{
		ScrollView
		{
			VStack(alignment: .leading, spacing: 16)
			{
				Text(ui("这些参数影响实际分包与等待，不改变576点打印头宽度。默认值来自本机已成功路径。")).foregroundStyle(.secondary)
				integer(ui("图像载荷 bytes（72的倍数）"), value: $lab.settings.packetBytes, range: 72...1008, step: 72)
				integer(ui("BLE分段上限 bytes"), value: $lab.settings.bleChunk, range: 20...180)
				integer(ui("BLE写入间隔 ms"), value: $lab.settings.writePauseMS, range: 5...200)
				integer(ui("图像帧间隔 ms"), value: $lab.settings.framePauseMS, range: 0...1000)
				integer(ui("单命令超时 秒"), value: $lab.settings.timeoutSeconds, range: 3...30)
				integer(ui("每份数据后等待 秒"), value: $lab.settings.finishWaitSeconds, range: 1...15)
				Text(ui("设备报告最大写入") + " \(lab.packetLimit) bytes · " + ui("实际取设备与用户上限中的较小值。协议握手和CRC固定使用已验证参数，不接受无依据的宽度/固件修改。"))
				Button(ui("导出完整参数预设"), action: lab.exportPreset)
			}
		}.disabled(lab.busy)
	}
	var logView: some View
	{
		VStack
		{
			HStack
			{
				TextField(ui("过滤日志"), text: $lab.logFilter).textFieldStyle(.roundedBorder)
				Button(ui("导出JSON"), action: lab.export)
				Button(ui("清空显示"))
				{
					lab.logs = []
				}
			}
			ScrollView
			{
				LazyVStack(alignment: .leading, spacing: 5)
				{
					ForEach(
						lab.logs.reversed().filter
						{
							lab.logFilter.isEmpty || ($0.type + $0.text).localizedCaseInsensitiveContains(lab.logFilter)
						}
					)
					{
						r in
						HStack(alignment: .top)
						{
							Text(r.time, style: .time).frame(width: 75, alignment: .leading)
							Text(r.type).foregroundStyle(r.type.contains("ERROR") ? .red : .blue).frame(
								width: 110, alignment: .leading)
							Text(r.text).textSelection(.enabled).frame(maxWidth: .infinity, alignment: .leading)
						}.font(.system(size: 11, design: .monospaced))
					}
				}
			}.background(.quaternary.opacity(0.3))
			Text(ui("最新日志在上 · 最近4000条 · 完整帧、BLE分段、原始通知、CRC与错误")).font(.caption).foregroundStyle(.secondary)
		}
	}
	func slider(_ title: String, value: Binding<Double>, range: ClosedRange<Double>, step: Double) -> some View
	{
		VStack(alignment: .leading, spacing: 4)
		{
			HStack
			{
				Text(title)
				Spacer()
				Text(value.wrappedValue.formatted(.number.precision(.fractionLength(step < 1 ? 1 : 0))))
					.monospacedDigit().foregroundStyle(.secondary)
			}
			Slider(value: value, in: range, step: step)
		}
	}
	func integer(_ title: String, value: Binding<Int>, range: ClosedRange<Int>, step: Int = 1) -> some View
	{
		HStack
		{
			Text(title)
			Spacer()
			TextField("", value: value, format: .number).multilineTextAlignment(.trailing).frame(width: 65)
				.textFieldStyle(.roundedBorder)
			Stepper("", value: value, in: range, step: step).labelsHidden()
		}
	}
}
