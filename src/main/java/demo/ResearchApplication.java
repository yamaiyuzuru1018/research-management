package demo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication @RestController @RequestMapping("/api")
public class ResearchApplication {
    private static final Map<String,List<String>> FIELDS=Map.of(
        "research_projects",List.of("title","leader","department","budget","started_on","status","description"),
        "research_processes",List.of("project_id","stage","happened_on","content","operator"),
        "research_results",List.of("project_id","title","result_type","completed_on","authors","summary"),
        "feedback",List.of("author","content"),
        "academic_activities",List.of("title","category","location","activity_on","organizer","description","status"),
        "activity_applications",List.of("activity_id","applicant","department","reason","status"),
        "operation_logs",List.of("operator","module","action","detail")
    );
    private final JdbcTemplate db;
    public ResearchApplication(JdbcTemplate db){this.db=db;}
    public static void main(String[] args){SpringApplication.run(ResearchApplication.class,args);}
    @GetMapping("/{module}") List<Map<String,Object>> list(@PathVariable String module){fields(module);return db.queryForList("SELECT * FROM "+module+" ORDER BY id DESC");}
    @PostMapping("/{module}") @ResponseStatus(HttpStatus.CREATED)
    void create(@PathVariable String module,@RequestBody Map<String,Object> input){
        List<String> cols=fields(module);List<Object> args=new ArrayList<>();for(String col:cols)args.add(validate(col,input.get(col)));
        String table=module.equals("activity_applications")?"activity_applications":module;
        db.update("INSERT INTO "+table+" ("+String.join(",",cols)+") VALUES ("+String.join(",",Collections.nCopies(cols.size(),"?"))+")",args.toArray());
    }
    @PutMapping("/{module}/{id}") void edit(@PathVariable String module,@PathVariable long id,@RequestBody Map<String,Object> input){
        if(!List.of("research_projects","academic_activities").contains(module))throw error(HttpStatus.METHOD_NOT_ALLOWED,"此模块保留历史记录");
        List<String> cols=fields(module);List<Object> args=new ArrayList<>();for(String col:cols)args.add(validate(col,input.get(col)));args.add(id);
        String set=String.join(",",cols.stream().map(c->c+"=?").toList());if(db.update("UPDATE "+module+" SET "+set+" WHERE id=?",args.toArray())==0)throw error(HttpStatus.NOT_FOUND,"记录不存在");
    }
    @DeleteMapping("/{module}/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void delete(@PathVariable String module,@PathVariable long id){
        if(!List.of("research_projects","academic_activities").contains(module))throw error(HttpStatus.METHOD_NOT_ALLOWED,"此模块保留历史记录");
        if(db.update("DELETE FROM "+module+" WHERE id=?",id)==0)throw error(HttpStatus.NOT_FOUND,"记录不存在");
    }
    private List<String> fields(String module){var cols=FIELDS.get(module);if(cols==null)throw error(HttpStatus.NOT_FOUND,"模块不存在");return cols;}
    private Object validate(String col,Object value){
        if(col.endsWith("_on")){try{return LocalDate.parse(String.valueOf(value));}catch(DateTimeParseException e){throw error(HttpStatus.BAD_REQUEST,"日期格式无效");}}
        if(col.endsWith("_id")){try{long id=Long.parseLong(String.valueOf(value));if(id>0)return id;}catch(NumberFormatException ignored){}throw error(HttpStatus.BAD_REQUEST,"请选择有效关联记录");}
        if(col.equals("budget")){try{BigDecimal n=new BigDecimal(String.valueOf(value));if(n.signum()>=0&&n.scale()<=2)return n;}catch(NumberFormatException ignored){}throw error(HttpStatus.BAD_REQUEST,"经费应为非负金额且最多两位小数");}
        int max=switch(col){case "title"->150;case "description","content","summary"->1500;case "reason","detail"->1000;case "authors"->300;case "location"->150;default->120;};
        if(value instanceof String s&&!s.isBlank()&&s.strip().length()<=max)return s.strip();throw error(HttpStatus.BAD_REQUEST,"字段 "+col+" 不能为空或长度超限");
    }
    private ResponseStatusException error(HttpStatus s,String m){return new ResponseStatusException(s,m);}
    @ExceptionHandler(ResponseStatusException.class) ResponseEntity<Map<String,String>> problem(ResponseStatusException e){return ResponseEntity.status(e.getStatus()).body(Map.of("error",e.getReason()));}
    @ExceptionHandler(DataIntegrityViolationException.class) @ResponseStatus(HttpStatus.CONFLICT) Map<String,String> conflict(){return Map.of("error","关联记录不存在或仍被其他业务记录引用");}
}
