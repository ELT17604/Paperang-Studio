# Remote printing and deployment

Open the Relay HTTPS address to submit or track a job in the browser. A MacClient or WinClient receiver forwards accepted jobs to the printer. [WebPrint](WEB.md) is a separate workspace for direct Web Bluetooth printing. See [server installation](../Server/README.md), [managed upgrade and rollback](UPGRADE-v0.3.2.md) and [Relay authentication](AUTH-v2.md).

Use the footer to select English, Simplified Chinese, Japanese or Swedish. The draft and drawing stay in the browser during a language change. The receiver can read submitted content. If the connection drops after submission, check the receipt before sending another copy.

WinClient → Remote printing saves the Relay URL and paired owner file or scoped M execution credential. Printer selection is on the Printer page; C administration has its own Management page. See the [Windows guide](WINDOWS.md). Mac Remote printing selects its paired owner file or scoped M credential; its C panel owns history, preview and administration. Clients poll outward, need no public inbound port, and retain local template/density/feed control. Both text and raster1 are supported.

The submission page uses persistent secure browser sessions. Anonymous browsers must register before posting. An explicit A credential gets an acceptance response. Anonymous browser identities and B credentials can read their own job status. C can read complete history and submission metadata. M fetches a job payload after claiming it using the active claim secret. Unknown output requires manual review. A job marked sent has reached the printer transport and can be confirmed after checking the paper.
