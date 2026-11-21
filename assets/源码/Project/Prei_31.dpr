program Prei_31;

uses
  Forms,
  Rei_31 in 'REI_31.PAS' {Rei40_31};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_31, Rei40_31);
  Application.Run;
end.
