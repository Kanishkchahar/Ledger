package com.ledger.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.ledger.app.data.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.*

object ExportUtil {
    val formats = mapOf("CSV" to "text/csv","PDF" to "application/pdf",
        "XLSX" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")

    fun export(context:Context,entries:List<Entry>,format:String,title:String):Intent {
        val dir=File(context.cacheDir,"exports").apply { mkdirs() }
        dir.listFiles()?.filter { it.lastModified() < System.currentTimeMillis()-86400000 }?.forEach { it.delete() }
        val file=File.createTempFile("Ledger_",".${format.lowercase()}",dir)
        val date=SimpleDateFormat("yyyy-MM-dd",Locale.US)
        val rows=listOf(listOf("Person","Type","Amount","Date","Note","Account","Category")) + entries.map { (t,name) ->
            listOf(name,if(t.type==TransactionType.GAVE) "I Gave" else "I Received",
                Formatting.decimal(t.amount),date.format(Date(t.date)),t.note,t.account,t.category)
        }
        when(format) {
            "CSV" -> file.bufferedWriter().use { writer ->
                rows.forEachIndexed { i,row ->
                    writer.appendLine(row.mapIndexed { col,text ->
                        if(i==0 || col in 1..3) text else quote(text)
                    }.joinToString(","))
                }
            }
            "PDF" -> pdf(file,title,rows,entries.sumOf { if(it.txn.type==TransactionType.GAVE) it.txn.amount else -it.txn.amount })
            "XLSX" -> xlsx(file,rows)
        }
        val uri=FileProvider.getUriForFile(context,"${context.packageName}.fileprovider",file)
        return Intent(Intent.ACTION_SEND).setType(formats.getValue(format)).putExtra(Intent.EXTRA_STREAM,uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    private fun quote(text:String):String {
        val safe=if(text.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$text" else text
        return "\"" + safe.replace("\"","\"\"") + "\""
    }

    private fun pdf(file:File,title:String,rows:List<List<String>>,net:Long) {
        val doc = PdfDocument()
        try {
            val paint=Paint(Paint.ANTI_ALIAS_FLAG)
            val widths=listOf(100,74,110,80,236,88,86)
            val lines=rows.drop(1).flatMap { row ->
                val cells=row.mapIndexed { i,text ->
                    val lines=mutableListOf<String>()
                    paint.textSize=10f
                    for(line in text.lines()) {
                        var pos=0
                        while(pos<line.length) {
                            val count=paint.breakText(line,pos,line.length,true,widths[i]-8f,null).coerceAtLeast(1)
                            lines.add(line.substring(pos,pos+count))
                            pos+=count
                        }
                    }
                    lines
                }
                List(cells.maxOf { it.size }) { n -> cells.map { it.getOrNull(n).orEmpty() } }
            }
            lines.chunked(28).ifEmpty { listOf(emptyList()) }.forEachIndexed { page,chunk ->
                val sheet=doc.startPage(PdfDocument.PageInfo.Builder(842,595,page+1).create())
                val canvas=sheet.canvas
                paint.textSize=17f; paint.color=0xff16493c.toInt()
                canvas.drawText("Ledger   ·   "+title.take(60),32f,36f,paint)
                paint.textSize=11f
                canvas.drawText("Net given less received   ${Formatting.amount(net)}",32f,58f,paint)
                canvas.drawText("Page ${page+1}",740f,58f,paint)
                paint.textSize=10f
                (listOf(rows.first())+chunk).forEachIndexed { index,row ->
                    var x=32f
                    paint.isFakeBoldText=index==0
                    row.forEachIndexed { i,cell ->
                        canvas.drawText(cell,x,88f+index*17f,paint)
                        x+=widths[i]
                    }
                }
                doc.finishPage(sheet)
            }
            file.outputStream().use(doc::writeTo)
        } finally { doc.close() }
    }

    private fun xlsx(file:File,rows:List<List<String>>) {
        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            fun entry(name:String,content:String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray()); zip.closeEntry()
            }
            val ns="http://schemas.openxmlformats.org"
            val rel="$ns/officeDocument/2006/relationships"
            val sheet="$ns/spreadsheetml/2006/main"
            val type="application/vnd.openxmlformats-officedocument.spreadsheetml"
            entry("[Content_Types].xml","""<Types xmlns="$ns/package/2006/content-types">
                <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                <Default Extension="xml" ContentType="application/xml"/>
                <Override PartName="/xl/workbook.xml" ContentType="$type.sheet.main+xml"/>
                <Override PartName="/xl/worksheets/sheet1.xml" ContentType="$type.worksheet+xml"/></Types>""")
            fun relationship(kind:String,target:String) = """<Relationships xmlns="$ns/package/2006/relationships">
                <Relationship Id="rId1" Type="$rel/$kind" Target="$target"/></Relationships>"""
            entry("_rels/.rels",relationship("officeDocument","xl/workbook.xml"))
            entry("xl/_rels/workbook.xml.rels",relationship("worksheet","worksheets/sheet1.xml"))
            entry("xl/workbook.xml","""<workbook xmlns="$sheet" xmlns:r="$rel"><sheets>
                <sheet name="Ledger" sheetId="1" r:id="rId1"/></sheets></workbook>""")
            entry("xl/worksheets/sheet1.xml",buildString {
                append("""<worksheet xmlns="$sheet"><cols><col min="1" max="7" width="22" customWidth="1"/></cols><sheetData>""")
                rows.forEachIndexed { n,row ->
                    append("<row>")
                    row.forEachIndexed { i,value ->
                        if(n>0 && i==2) append("<c><v>$value</v></c>")
                        else {
                            val text=TextUtils.htmlEncode(value.filter { it>=' ' || it=='\n' || it=='\t' })
                            append("""<c t="inlineStr"><is><t xml:space="preserve">$text</t></is></c>""")
                        }
                    }
                    append("</row>")
                }
                append("</sheetData></worksheet>")
            })
        }
    }
}
